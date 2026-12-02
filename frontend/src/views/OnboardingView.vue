<script setup>
// Onboarding — ghidul de bun venit pentru un cont nou, în 4 pași:
//   1. Bun venit   2. Stilul și ocaziile tale (se pot sări)   3. Primele piese, scanate cu AI   4. Gata
// La pasul 3 poți alege mai multe poze deodată: fiecare e trimisă la AI (câte 2 în paralel), apare ca un card
// pe care îl adaugi sau îl arunci, iar piesele deja adăugate se pot șterge (de ex. dacă ai pus ceva de două ori).
// Alegerile se salvează cu PUT /api/users/me/onboarding și ajung la AI Stylist (în profilul din prompt).
// La final (sau la "Skip") marcăm onboarding-ul ca terminat, ca ghidul să nu mai apară.
// Aceeași pagină pe PC și pe telefon; are stilurile ei, ca să arate la fel în ambele interfețe.
//
// Pornire rapidă (ca nimeni să nu renunțe pentru că trebuie să-și fotografieze toată garderoba):
//  - „Try a sample wardrobe”: primești o garderobă demo (piese marcate SAMPLE, se șterg dintr-o apăsare)
//  - „Several pieces in one photo”: pui mai multe haine pe pat, o singură poză, AI-ul le găsește pe toate
//    și decupează poza fiecăreia
// Pe /add-pieces pagina arată doar pasul cu piesele (fără ghid), ca să adaugi haine oricând.
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import AppIcon from '@/components/app/AppIcon.vue'
import GarmentTile from '@/components/app/GarmentTile.vue'
import { accountApi, wardrobeApi } from '@/api'
import { choosePhoto, choosePhotos, cropPhoto, isTouchDevice, MAX_AT_ONCE } from '@/lib/photo'
import { garmentIcon, parseColors, quickToForm, scanToForm } from '@/lib/wardrobe'
import { auth, setUser } from '@/stores/auth'

const STYLES = [
  { value: 'Classic & Tailored', hint: 'Suits, blazers, polished shoes' },
  { value: 'Smart Casual', hint: 'Chinos, knitwear, loafers' },
  { value: 'Quiet Luxury', hint: 'Neutral tones, fine fabrics, no logos' },
  { value: 'Minimalist', hint: 'Few pieces, clean lines' },
  { value: 'Rugged & Workwear', hint: 'Denim, boots, field jackets' },
  { value: 'Streetwear', hint: 'Sneakers, hoodies, relaxed fits' }
]
const OCCASIONS = [
  'Everyday / Smart Casual',
  'University / Work',
  'Formal / Tailored',
  'Date / Evening',
  'Weekend / Relaxed',
  'Gym / Active'
]
const GOAL = 3

const router = useRouter()
const route = useRoute()
const addMode = route.name === 'add-pieces' // doar „Add pieces”, fără ghid
const step = ref(addMode ? 3 : 1)
const style = ref(auth.user?.preferredStyle || '')
const occasions = ref([...(auth.user?.usualOccasions || [])])
const pieces = ref(0)
const added = ref([]) // piesele adăugate aici: { id, form, uri }
const queue = ref([]) // pozele în lucru: { key, photo, status: 'scanning' | 'ready' | 'error' | 'adding', form, error }
const saving = ref(false)
const error = ref('')
const touch = isTouchDevice()
const firstName = (auth.user?.username || '').split(/\s+/)[0]

onMounted(() => {
  wardrobeApi.list().then((list) => (pieces.value = list.length)).catch(() => {})
})

const progress = computed(() => Math.min(pieces.value, GOAL))
const toggleOccasion = (o) => {
  occasions.value = occasions.value.includes(o) ? occasions.value.filter((x) => x !== o) : [...occasions.value, o]
}

async function savePreferences() {
  error.value = ''
  saving.value = true
  try {
    setUser(await accountApi.onboarding({ preferredStyle: style.value, usualOccasions: occasions.value }))
    step.value = 3
  } catch (e) {
    error.value = e.message || 'Could not save your preferences.'
  } finally {
    saving.value = false
  }
}

// Pasul 3: poze → AI → confirmi → piesele intră în garderobă (cu poza atașată)
let nextKey = 0
const ready = computed(() => queue.value.filter((q) => q.status === 'ready'))
const busyScanning = computed(() => queue.value.some((q) => q.status === 'scanning'))

/** Numele normalizat, ca să recunoaștem o piesă pusă de două ori. */
const nameKey = (form) => (form?.customName || '').trim().toLowerCase()
function isDuplicate(entry) {
  const key = nameKey(entry.form)
  if (!key) return false
  return added.value.some((a) => nameKey(a.form) === key) ||
    queue.value.some((q) => q !== entry && q.status === 'ready' && nameKey(q.form) === key && q.key < entry.key)
}

async function scanMany() {
  error.value = ''
  const photos = await choosePhotos()
  if (!photos.length) return
  const entries = photos.map((photo) => ({ key: nextKey++, photo, status: 'scanning', form: null, error: '' }))
  queue.value = [...queue.value, ...entries]

  // câte 2 cereri la AI în același timp: mai repede decât una câte una, fără să supraîncărcăm serverul
  const pending = [...entries]
  const worker = async () => {
    while (pending.length) {
      const entry = pending.shift()
      const item = queue.value.find((q) => q.key === entry.key)
      if (!item) continue // a fost aruncată între timp
      try {
        item.form = scanToForm(await wardrobeApi.scan({ mimeType: entry.photo.mimeType, data: entry.photo.data }))
        item.status = 'ready'
      } catch (e) {
        item.status = 'error'
        item.error = e.message || 'Could not recognise this piece.'
      }
    }
  }
  await Promise.all([worker(), worker()])
}

const discard = (entry) => {
  queue.value = queue.value.filter((q) => q.key !== entry.key)
}

async function addOne(entry) {
  entry.status = 'adding'
  try {
    const created = await wardrobeApi.create(entry.form)
    try {
      await wardrobeApi.setPhoto(created.id, { mimeType: entry.photo.mimeType, data: entry.photo.data })
    } catch {
      /* piesa e salvată; poza se poate pune mai târziu */
    }
    added.value = [...added.value, { id: created.id, form: entry.form, uri: entry.photo.uri }]
    pieces.value++
    discard(entry)
  } catch (e) {
    entry.status = 'ready'
    error.value = e.message || 'Could not add the piece.'
  }
}

async function addAll() {
  saving.value = true
  error.value = ''
  for (const entry of [...ready.value]) {
    if (!isDuplicate(entry)) await addOne(entry) // dublurile rămân, ca să decizi tu
  }
  saving.value = false
}

// Șterge din garderobă o piesă adăugată aici (DELETE /api/wardrobe/{id})
async function removeAdded(piece) {
  error.value = ''
  try {
    await wardrobeApi.remove(piece.id)
    added.value = added.value.filter((a) => a.id !== piece.id)
    pieces.value = Math.max(0, pieces.value - 1)
  } catch (e) {
    error.value = e.message || 'Could not remove the piece.'
  }
}

// --- Mai multe piese într-o singură poză ---
const groupScanning = ref(false)
async function scanGroup() {
  error.value = ''
  const photo = await choosePhoto()
  if (!photo) return
  groupScanning.value = true
  try {
    const found = await wardrobeApi.scanMany({ mimeType: photo.mimeType, data: photo.data })
    const entries = []
    for (const piece of found) {
      let own = photo
      if (piece.box) {
        try { own = await cropPhoto(photo, piece.box) } catch { own = photo }
      }
      entries.push({ key: nextKey++, photo: own, status: 'ready', form: quickToForm(piece), error: '' })
    }
    queue.value = [...queue.value, ...entries]
  } catch (e) {
    error.value = e.message || 'Could not find the pieces in this photo.'
  } finally {
    groupScanning.value = false
  }
}

// --- Garderoba demo ---
const sampleAdded = ref(0)
async function trySample() {
  error.value = ''
  saving.value = true
  try {
    const res = await wardrobeApi.addSample()
    sampleAdded.value = res.added || 0
    await wardrobeApi.list().then((list) => (pieces.value = list.length)).catch(() => {})
    if (addMode) router.replace('/wardrobe')
    else step.value = 4
  } catch (e) {
    error.value = e.message || 'Could not add the sample wardrobe.'
  } finally {
    saving.value = false
  }
}

async function finish(target) {
  if (addMode) {
    router.replace(target === '/' ? '/wardrobe' : target)
    return
  }
  saving.value = true
  try {
    setUser(await accountApi.onboarding({ completed: true }))
  } catch {
    // dacă nu merge salvarea, nu blocăm userul în ghid
    setUser({ ...auth.user, onboardingCompleted: true })
  } finally {
    saving.value = false
  }
  router.replace(target)
}
</script>

<template>
  <div class="onboarding">
    <div class="top">
      <span class="brand">RetroFit</span>
      <div class="dots" aria-hidden="true">
        <template v-if="!addMode"><span v-for="n in 4" :key="n" :class="['dot', { on: n <= step }]"></span></template>
      </div>
      <button v-if="addMode" class="skip" type="button" @click="router.back()">Close</button>
      <button v-else-if="step < 4" class="skip" type="button" :disabled="saving" @click="finish('/')">Skip</button>
    </div>

    <Transition name="ob" mode="out-in">
      <!-- 1. Bun venit -->
      <section v-if="step === 1" key="1" class="card center">
        <span class="badge"><AppIcon name="sparkle" :size="30" color="#E5C99B" /></span>
        <p class="kicker">Welcome to the atelier</p>
        <h1 class="title">Welcome{{ firstName ? `, ${firstName}` : '' }}.</h1>
        <p class="lead">
          In two minutes we'll set up your digital wardrobe, so your personal stylist can dress you from the clothes you already own.
        </p>
        <button class="primary" type="button" @click="step = 2">Let's begin</button>
        <button class="ghost" type="button" :disabled="saving" @click="trySample">{{ saving ? 'Adding…' : 'Just exploring? Try a sample wardrobe' }}</button>
        <p v-if="error" class="error">{{ error }}</p>
      </section>

      <!-- 2. Stil și ocazii -->
      <section v-else-if="step === 2" key="2" class="card">
        <p class="kicker">Step 1 of 2 · Your style</p>
        <h1 class="title small">How do you like to dress?</h1>
        <p class="lead">Your stylist uses this to tailor every suggestion. You can change it later.</p>

        <div class="styles">
          <button
            v-for="s in STYLES"
            :key="s.value"
            type="button"
            :class="['style', { on: style === s.value }]"
            @click="style = style === s.value ? '' : s.value"
          >
            <span class="style-name">{{ s.value }}</span>
            <span class="style-hint">{{ s.hint }}</span>
          </button>
        </div>

        <p class="label">What do you usually dress for?</p>
        <div class="chips">
          <button v-for="o in OCCASIONS" :key="o" type="button" :class="['chip', { on: occasions.includes(o) }]" @click="toggleOccasion(o)">
            {{ o }}
          </button>
        </div>

        <p v-if="error" class="error">{{ error }}</p>
        <div class="actions">
          <button class="ghost" type="button" @click="step = 3">Skip this step</button>
          <button class="primary" type="button" :disabled="saving" @click="savePreferences">{{ saving ? 'Saving…' : 'Continue' }}</button>
        </div>
      </section>

      <!-- 3. Primele piese -->
      <section v-else-if="step === 3" key="3" class="card">
        <template v-if="addMode">
          <p class="kicker">Your wardrobe</p>
          <h1 class="title small">Add your pieces.</h1>
          <p class="lead">Photograph one piece at a time, or lay several on the bed and take one photo — the AI finds each piece and fills in the details.</p>
        </template>
        <template v-else>
          <p class="kicker">Step 2 of 2 · Your first pieces</p>
          <h1 class="title small">Add {{ GOAL }} pieces to start.</h1>
          <p class="lead">
            {{ touch ? 'Take a photo of a piece' : 'Choose a photo of a piece' }} — the AI recognises it and fills in the details. One tap to add it.
          </p>

          <div class="progress">
            <span v-for="n in GOAL" :key="n" :class="['bar', { on: n <= progress }]"></span>
            <span class="progress-text">{{ progress }}/{{ GOAL }}</span>
          </div>
        </template>

        <!-- două feluri de a adăuga: o poză per piesă, sau mai multe piese într-o singură poză -->
        <div class="add-ways">
          <button class="scan-btn" type="button" :disabled="busyScanning || groupScanning" @click="scanMany">
            <AppIcon :name="touch ? 'camera' : 'image'" :size="20" />
            <span class="way-text">
              <span>{{ busyScanning ? 'Scanning…' : 'One photo per piece' }}</span>
              <small>Up to {{ MAX_AT_ONCE }} photos at once</small>
            </span>
          </button>
          <button class="scan-btn alt" type="button" :disabled="busyScanning || groupScanning" @click="scanGroup">
            <AppIcon name="sparkle" :size="20" />
            <span class="way-text">
              <span>{{ groupScanning ? 'Finding the pieces…' : 'Several pieces, one photo' }}</span>
              <small>Lay them out, take one photo</small>
            </span>
          </button>
        </div>

        <!-- Pozele în lucru: fiecare devine un card cu ce a recunoscut AI-ul -->
        <div v-if="queue.length" class="results">
          <div v-for="q in queue" :key="q.key" :class="['result', { dim: q.status === 'adding' }]">
            <div class="result-photo-wrap">
              <img :src="q.photo.uri" alt="" class="result-photo" />
              <span v-if="q.status === 'scanning'" class="result-spin"><span class="spin"></span></span>
            </div>
            <div class="result-text">
              <template v-if="q.status === 'scanning'">
                <span class="result-name muted">Identifying…</span>
                <span class="result-meta">The AI is reading the piece.</span>
              </template>
              <template v-else-if="q.status === 'error'">
                <span class="result-name muted">Not recognised</span>
                <span class="result-meta">{{ q.error }}</span>
              </template>
              <template v-else>
                <span class="result-name">{{ q.form.customName }}</span>
                <span class="result-meta">{{ q.form.category }} · {{ q.form.fabric }} · {{ q.form.fit }}</span>
                <span class="result-colors">
                  <span v-for="c in parseColors(q.form.color)" :key="c.hex" class="swatch" :style="{ backgroundColor: c.hex }" :title="c.name"></span>
                </span>
                <span v-if="isDuplicate(q)" class="dup">Looks like a duplicate</span>
              </template>
            </div>
            <div class="result-actions">
              <button v-if="q.status === 'ready' || q.status === 'adding'" class="small primary" type="button" :disabled="q.status === 'adding'" @click="addOne(q)">
                {{ q.status === 'adding' ? 'Adding…' : 'Add' }}
              </button>
              <button class="small ghost" type="button" :disabled="q.status === 'adding'" @click="discard(q)">Discard</button>
            </div>
          </div>
          <button v-if="ready.length > 1" class="primary" type="button" :disabled="saving" @click="addAll">
            {{ saving ? 'Adding…' : `Add all (${ready.filter((r) => !isDuplicate(r)).length})` }}
          </button>
        </div>

        <!-- Piesele deja adăugate; × le șterge din garderobă -->
        <div v-if="added.length" class="added">
          <p class="label">Added to your wardrobe</p>
          <div class="added-grid">
            <div v-for="a in added" :key="a.id" class="added-item">
              <div class="added-tile">
                <GarmentTile :icon="garmentIcon(a.form.category, a.form.fit, a.form.customName)" :swatches="parseColors(a.form.color)" :photo="a.uri" size="sm" />
                <button class="remove" type="button" :aria-label="`Remove ${a.form.customName}`" title="Remove from wardrobe" @click="removeAdded(a)">×</button>
              </div>
              <span>{{ a.form.customName }}</span>
            </div>
          </div>
        </div>

        <!-- nu ai hainele la îndemână? încerci aplicația cu o garderobă demo -->
        <div v-if="!added.length && !queue.length" class="sample-offer">
          <div class="sample-text">
            <span class="sample-title">No time right now?</span>
            <span class="sample-sub">Try RetroFIT with a sample wardrobe of 26 classic pieces. They're marked SAMPLE and you can remove them with one tap.</span>
          </div>
          <button class="ghost sample-btn" type="button" :disabled="saving" @click="trySample">{{ saving ? 'Adding…' : 'Try a sample wardrobe' }}</button>
        </div>

        <p v-if="error" class="error">{{ error }}</p>
        <div v-if="addMode" class="actions">
          <button class="primary" type="button" @click="finish('/wardrobe')">Done</button>
        </div>
        <div v-else class="actions">
          <button class="ghost" type="button" @click="step = 4">{{ progress >= GOAL ? 'Back' : 'I\'ll add them later' }}</button>
          <button class="primary" type="button" :disabled="progress < GOAL" @click="step = 4">Continue</button>
        </div>
      </section>

      <!-- 4. Gata -->
      <section v-else key="4" class="card center">
        <span class="badge"><AppIcon name="check" :size="30" color="#E5C99B" /></span>
        <p class="kicker">All set</p>
        <h1 class="title">Your atelier is ready.</h1>
        <p class="lead">
          <template v-if="sampleAdded">Your sample wardrobe is ready: {{ sampleAdded }} pieces, marked SAMPLE. Add your own clothes whenever you like, then remove the samples from your wardrobe.</template>
          <template v-else>{{ pieces ? `${pieces} ${pieces === 1 ? 'piece' : 'pieces'} in your wardrobe.` : 'Add pieces whenever you like.' }}</template>
          Ask your stylist for a first outfit — it already knows {{ style ? 'your style and your clothes' : 'your clothes' }}.
        </p>
        <button class="primary" type="button" :disabled="saving" @click="finish('/stylist')">Ask the stylist for an outfit</button>
        <button class="ghost" type="button" :disabled="saving" @click="finish('/wardrobe')">Go to my wardrobe</button>
      </section>
    </Transition>
  </div>
</template>

<style scoped>
.onboarding {
  min-height: 100vh;
  min-height: 100dvh;
  padding: calc(18px + env(safe-area-inset-top)) 20px 40px;
  background: radial-gradient(ellipse at top, #fbf8f3 0%, #f4eee4 55%, #ede5d8 100%);
  font-family: 'Inter', system-ui, sans-serif;
  color: #4a4033;
  overflow-y: auto;
  box-sizing: border-box;
}
.onboarding * { box-sizing: border-box; }
.top { max-width: 640px; margin: 0 auto 22px; display: flex; align-items: center; gap: 14px; }
.brand { font-family: 'Playfair Display', Georgia, serif; font-weight: 600; font-size: 22px; color: #1b2d1e; }
.dots { flex: 1; display: flex; justify-content: center; gap: 6px; }
.dot { width: 22px; height: 4px; border-radius: 2px; background: rgba(27, 45, 30, 0.15); transition: background 0.3s; }
.dot.on { background: #1b2d1e; }
.skip { border: 0; background: none; font: inherit; font-size: 13.5px; font-weight: 500; color: #968a7a; cursor: pointer; }

.card {
  max-width: 640px;
  margin: 0 auto;
  padding: 30px 24px;
  border-radius: 28px;
  background: rgba(251, 248, 243, 0.92);
  border: 1px solid #fff;
  box-shadow: 0 18px 40px rgba(58, 46, 28, 0.1);
  display: flex;
  flex-direction: column;
  gap: 14px;
}
.card.center { align-items: center; text-align: center; padding-top: 40px; padding-bottom: 36px; }
.badge { width: 68px; height: 68px; border-radius: 50%; background: linear-gradient(135deg, #2e4b35, #1b2d1e); display: grid; place-items: center; margin-bottom: 4px; }
.kicker { margin: 0; font-size: 10.5px; font-weight: 500; letter-spacing: 2.6px; text-transform: uppercase; color: #7a6048; }
.title { margin: 0; font-family: 'Playfair Display', Georgia, serif; font-style: italic; font-weight: 600; font-size: clamp(32px, 7vw, 46px); line-height: 1.15; color: #1b2d1e; }
.title.small { font-size: clamp(26px, 5.5vw, 34px); }
.lead { margin: 0; font-size: 15px; line-height: 1.6; max-width: 480px; }
.label { margin: 10px 0 0; font-size: 11px; font-weight: 600; letter-spacing: 1.6px; text-transform: uppercase; color: #968a7a; }

.styles { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 10px; margin-top: 4px; }
.style {
  display: flex;
  flex-direction: column;
  gap: 3px;
  padding: 14px;
  border-radius: 16px;
  border: 1px solid rgba(27, 45, 30, 0.12);
  background: #fff;
  text-align: left;
  cursor: pointer;
  font: inherit;
  transition: border-color 0.15s, background 0.15s;
}
.style.on { border-color: #1b2d1e; background: #1b2d1e; }
.style-name { font-family: 'Playfair Display', Georgia, serif; font-weight: 600; font-size: 16px; color: #1b2d1e; }
.style-hint { font-size: 12px; line-height: 1.35; color: #968a7a; }
.style.on .style-name { color: #e5c99b; }
.style.on .style-hint { color: rgba(244, 238, 228, 0.75); }
.chips { display: flex; flex-wrap: wrap; gap: 8px; }
.chip {
  height: 36px;
  padding: 0 14px;
  border-radius: 999px;
  border: 1px solid rgba(27, 45, 30, 0.12);
  background: #fff;
  font: inherit;
  font-size: 13px;
  font-weight: 500;
  color: #4a4033;
  cursor: pointer;
}
.chip.on { background: #1b2d1e; border-color: #1b2d1e; color: #f4eee4; }

.primary, .ghost, .scan-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 10px;
  min-height: 52px;
  padding: 0 26px;
  border-radius: 16px;
  font: inherit;
  font-weight: 600;
  font-size: 13px;
  letter-spacing: 1.8px;
  text-transform: uppercase;
  cursor: pointer;
  transition: opacity 0.15s, transform 0.15s;
}
.primary { border: 0; background: linear-gradient(180deg, #2e4733, #1b2d1e); color: #f4eee4; box-shadow: 0 8px 20px rgba(27, 45, 30, 0.25); }
.primary:hover:not(:disabled) { transform: translateY(-1px); }
.primary:disabled { opacity: 0.45; cursor: default; box-shadow: none; }
.ghost { border: 1px solid rgba(27, 45, 30, 0.18); background: transparent; color: #1b2d1e; }
.card.center .primary, .card.center .ghost { width: 100%; max-width: 360px; }
.card.center .primary { margin-top: 10px; }
.actions { display: flex; gap: 10px; margin-top: 10px; }
.actions > * { flex: 1; padding: 0 14px; }
.scan-btn { width: 100%; min-height: 64px; border: 1.5px dashed rgba(27, 45, 30, 0.35); background: rgba(229, 201, 155, 0.18); color: #1b2d1e; }
.scan-btn:hover { background: rgba(229, 201, 155, 0.32); }

.progress { display: flex; align-items: center; gap: 6px; }
.bar { flex: 1; height: 6px; border-radius: 3px; background: rgba(27, 45, 30, 0.1); transition: background 0.3s; }
.bar.on { background: #a9823f; }
.progress-text { margin-left: 6px; font-size: 13px; font-weight: 600; color: #1b2d1e; }

.scan-btn:disabled { opacity: 0.6; cursor: wait; }
.tip { margin: -4px 0 0; font-size: 12.5px; color: #968a7a; }
.spin { width: 26px; height: 26px; border-radius: 50%; border: 2.5px solid rgba(229, 201, 155, 0.3); border-top-color: #e5c99b; animation: spin 0.8s linear infinite; }
@keyframes spin { to { transform: rotate(360deg); } }

.results { display: flex; flex-direction: column; gap: 10px; }
.result {
  display: grid;
  grid-template-columns: 76px 1fr;
  gap: 12px;
  padding: 12px;
  border-radius: 18px;
  background: #fff;
  border: 1px solid rgba(27, 45, 30, 0.1);
  animation: rise 0.25s ease both;
  transition: opacity 0.2s;
}
.result.dim { opacity: 0.6; }
@keyframes rise { from { opacity: 0; transform: translateY(6px); } to { opacity: 1; transform: none; } }
.result-photo-wrap { position: relative; width: 76px; height: 76px; }
.result-photo { width: 76px; height: 76px; border-radius: 14px; object-fit: cover; }
.result-spin { position: absolute; inset: 0; border-radius: 14px; background: rgba(27, 45, 30, 0.55); display: grid; place-items: center; }
.result-text { display: flex; flex-direction: column; gap: 3px; justify-content: center; min-width: 0; }
.result-name { font-family: 'Playfair Display', Georgia, serif; font-weight: 600; font-size: 16.5px; color: #1b2d1e; }
.result-name.muted { color: #968a7a; font-style: italic; }
.result-meta { font-size: 12.5px; color: #968a7a; }
.result-colors { display: flex; gap: 5px; margin-top: 2px; }
.swatch { width: 15px; height: 15px; border-radius: 50%; border: 1px solid rgba(0, 0, 0, 0.12); }
.dup { align-self: flex-start; margin-top: 4px; padding: 3px 9px; border-radius: 999px; background: rgba(154, 52, 38, 0.1); color: #9a3426; font-size: 11.5px; font-weight: 600; }
.result-actions { grid-column: 1 / -1; display: flex; gap: 8px; }
button.small { flex: 1; min-height: 42px !important; padding: 0 12px !important; font-size: 12px !important; border-radius: 12px !important; }

.added { display: flex; flex-direction: column; gap: 10px; }
.added .label { margin: 4px 0 0; }
.added-grid { display: flex; gap: 12px; flex-wrap: wrap; }
.added-item { width: 80px; display: flex; flex-direction: column; gap: 4px; font-size: 10.5px; line-height: 1.25; text-align: center; }
.added-item span { overflow: hidden; display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; }
.added-tile { position: relative; }
.remove {
  position: absolute;
  top: -6px;
  right: -6px;
  width: 24px;
  height: 24px;
  border-radius: 50%;
  border: 2px solid #fbf8f3;
  background: #9a3426;
  color: #fff;
  font-size: 15px;
  line-height: 1;
  display: grid;
  place-items: center;
  cursor: pointer;
  padding: 0;
}
.remove:hover { background: #7c281c; }

.error { margin: 0; padding: 12px 14px; border-left: 3px solid #9a3426; border-radius: 10px; background: rgba(154, 52, 38, 0.08); color: #9a3426; font-size: 14px; }

.ob-enter-active, .ob-leave-active { transition: opacity 0.25s ease, transform 0.25s ease; }
.ob-enter-from { opacity: 0; transform: translateY(14px); }
.ob-leave-to { opacity: 0; transform: translateY(-8px); }

@media (min-width: 821px) {
  .onboarding { min-height: calc(100vh - 80px); padding-top: 40px; }
  .card { padding: 40px 44px; }
  .styles { grid-template-columns: repeat(3, minmax(0, 1fr)); }
}

/* pornire rapidă */
.add-ways { display: grid; grid-template-columns: 1fr 1fr; gap: 10px; }
.add-ways .scan-btn { margin: 0; justify-content: flex-start; text-align: left; gap: 12px; padding-top: 12px; padding-bottom: 12px; height: auto; min-height: 64px; }
.add-ways .scan-btn.alt { background: #fbf8f3; color: #1b2d1e; border: 1px solid rgba(27, 45, 30, 0.25); }
.way-text { display: flex; flex-direction: column; gap: 2px; line-height: 1.25; }
.way-text small { font-size: 11.5px; font-weight: 500; letter-spacing: 0; text-transform: none; opacity: 0.75; }
.sample-offer { display: flex; align-items: center; gap: 14px; margin-top: 18px; padding: 16px; border-radius: 18px; border: 1px dashed rgba(27, 45, 30, 0.3); background: rgba(251, 248, 243, 0.7); }
.sample-text { flex: 1; display: flex; flex-direction: column; gap: 4px; }
.sample-title { font-family: 'Playfair Display', Georgia, serif; font-weight: 600; font-size: 17px; color: #1b2d1e; }
.sample-sub { font-size: 13px; line-height: 1.45; }
.sample-btn { flex-shrink: 0; margin: 0; }
@media (max-width: 560px) {
  .add-ways { grid-template-columns: 1fr; }
  .sample-offer { flex-direction: column; align-items: stretch; }
}
</style>
