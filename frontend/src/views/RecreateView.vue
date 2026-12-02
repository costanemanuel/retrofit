<script setup>
// „Recreate this look” — pui poza unei ținute care îți place (Pinterest, Instagram, o vitrină) și vezi
// cum o refaci din hainele tale: ce ai exact (MATCH), ce ai apropiat (CLOSE), ce îți lipsește (MISSING).
// Backend: POST /api/looks/recreate (AI-ul recunoaște piesele, codul caută cea mai apropiată piesă a ta).
// Piesele lipsă au buton spre „Should I buy it?”; „I wore this” salvează varianta ta în Outfit Journal.
// Aceeași pagină pe PC și pe telefon; are stilurile ei.
import { computed, ref } from 'vue'
import { useRouter } from 'vue-router'
import AppIcon from '@/components/app/AppIcon.vue'
import GarmentTile from '@/components/app/GarmentTile.vue'
import { looksApi, outfitsApi } from '@/api'
import { sendToBuyCheck } from '@/lib/buyCheckDraft'
import { openFilePicker, photoUrl, takePhoto } from '@/lib/photo'
import { garmentIcon, itemColor, itemIcon, itemName, parseColors } from '@/lib/wardrobe'

const router = useRouter()
const phase = ref('start') // start | scanning | result
const photo = ref(null)
const result = ref(null)
const error = ref('')
const busy = ref(false)
const worn = ref(false)

async function start(camera) {
  error.value = ''
  worn.value = false
  const picked = camera ? await takePhoto() : await openFilePicker()
  if (!picked) return
  photo.value = picked
  phase.value = 'scanning'
  try {
    result.value = await looksApi.recreate({ mimeType: picked.mimeType, data: picked.data })
    phase.value = 'result'
  } catch (e) {
    error.value = e.message || 'Could not read this look.'
    phase.value = 'start'
  }
}

function reset() {
  phase.value = 'start'
  result.value = null
  photo.value = null
  error.value = ''
}

function check(piece) {
  sendToBuyCheck(piece)
  router.push('/buy-check')
}

const yourPieces = computed(() => (result.value?.pieces ?? []).filter((p) => p.match).map((p) => p.match))

async function wearIt() {
  busy.value = true
  error.value = ''
  try {
    const d = new Date()
    await outfitsApi.create({
      title: 'Recreated look',
      occasion: 'Everyday',
      wornDate: `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`,
      itemIds: yourPieces.value.map((i) => i.id)
    })
    worn.value = true
  } catch (e) {
    error.value = e.message || 'Could not save it to your journal.'
  } finally {
    busy.value = false
  }
}

const LABEL = { MATCH: 'You have it', CLOSE: 'Close match', MISSING: 'Missing' }
const lookTile = (p) => ({ icon: garmentIcon(p.piece.category, p.piece.fit, p.piece.customName), swatches: parseColors(p.piece.color) })
</script>

<template>
  <div class="look">
    <!-- START -->
    <section v-if="phase === 'start'" class="hero">
      <p class="kicker light">Seen something you like?</p>
      <h1 class="hero-title">Recreate a look</h1>
      <p class="hero-text">
        Add a photo of an outfit — from Pinterest, Instagram or a shop window. We find each piece in your own wardrobe
        and tell you exactly what's missing.
      </p>
      <div class="start-row">
        <button class="gold" type="button" @click="start(true)"><AppIcon name="camera" :size="18" />Take a photo</button>
        <button class="gold-outline" type="button" @click="start(false)"><AppIcon name="image" :size="18" />Choose a photo</button>
      </div>
      <p v-if="error" class="error light-error">{{ error }}</p>
    </section>

    <!-- SCANNING -->
    <section v-else-if="phase === 'scanning'" class="scanning">
      <img v-if="photo" :src="photo.uri" alt="" />
      <div class="scanning-shade">
        <span class="spin"></span>
        <h2>Reading the look…</h2>
        <p>Recognising each piece and searching your wardrobe.</p>
      </div>
    </section>

    <!-- RESULT -->
    <template v-else-if="result">
      <section class="summary">
        <img :src="photo.uri" alt="" class="inspo" />
        <div class="summary-text">
          <p class="kicker light">Your version</p>
          <h2 class="summary-title">{{ result.summary }}</h2>
          <div class="counts">
            <span class="count match">{{ result.exact }} exact</span>
            <span class="count close">{{ result.close }} close</span>
            <span class="count missing">{{ result.missing }} missing</span>
          </div>
        </div>
      </section>

      <section class="rows">
        <article v-for="(p, i) in result.pieces" :key="i" :class="['row', p.quality.toLowerCase()]">
          <div class="side">
            <GarmentTile v-bind="lookTile(p)" size="sm" />
            <div class="side-text">
              <span class="small-label">In the photo</span>
              <span class="name">{{ p.piece.customName }}</span>
            </div>
          </div>
          <AppIcon name="arrow" :size="18" class="arrow" />
          <div class="side">
            <template v-if="p.match">
              <GarmentTile :icon="itemIcon(p.match)" :swatches="parseColors(itemColor(p.match)).slice(0, 1)" :photo="photoUrl(p.match)" size="sm" />
              <div class="side-text">
                <span :class="['small-label', p.quality.toLowerCase()]">{{ LABEL[p.quality] }}</span>
                <span class="name">{{ itemName(p.match) }}</span>
                <span v-if="p.quality === 'CLOSE'" class="note">{{ p.note }}</span>
              </div>
            </template>
            <template v-else>
              <div class="side-text">
                <span class="small-label missing">Missing</span>
                <span class="note">{{ p.note }}</span>
                <button class="check" type="button" @click="check(p.piece)">Should I buy it?</button>
              </div>
            </template>
          </div>
        </article>
      </section>

      <p v-if="error" class="error">{{ error }}</p>
      <p v-if="worn" class="done">Saved to your Outfit Journal.</p>
      <div class="actions">
        <button v-if="!worn && yourPieces.length >= 2" class="dark" type="button" :disabled="busy" @click="wearIt">
          <AppIcon name="check" :size="16" />I wore my version
        </button>
        <button class="outline" type="button" @click="reset">Try another look</button>
      </div>
    </template>
  </div>
</template>

<style scoped>
.look {
  max-width: 980px;
  margin: 0 auto;
  padding: 0.75rem 1.25rem 3.75rem;
  display: flex;
  flex-direction: column;
  gap: 1rem;
  font-family: 'Inter', system-ui, sans-serif;
  color: #4a4033;
  box-sizing: border-box;
}
.look * { box-sizing: border-box; }
.kicker { margin: 0; font-size: 0.66rem; font-weight: 500; letter-spacing: 0.16rem; text-transform: uppercase; color: #7a6048; }
.kicker.light { color: #e5c99b; }

.hero, .summary {
  border-radius: 1.625rem;
  padding: 1.625rem 1.375rem;
  background: linear-gradient(135deg, #2e4b35 0%, #1b2d1e 60%, #132119 100%);
  box-shadow: 0 0.75rem 1.875rem rgba(19, 33, 25, 0.3);
  color: #f4eee4;
  display: flex;
  flex-direction: column;
  gap: 0.75rem;
}
.hero-title { margin: 0; font-family: 'Playfair Display', Georgia, serif; font-style: italic; font-weight: 600; font-size: clamp(2.1rem, 7vw, 3.25rem); line-height: 1.1; color: #fff8ec; }
.hero-text { margin: 0; font-size: 0.95rem; line-height: 1.6; color: rgba(244, 238, 228, 0.82); max-width: 38rem; }
.start-row { display: flex; flex-wrap: wrap; gap: 0.625rem; margin-top: 0.25rem; }
.gold, .gold-outline {
  display: inline-flex;
  align-items: center;
  gap: 0.5rem;
  min-height: 3.125rem;
  padding: 0 1.5rem;
  border-radius: 999px;
  font: inherit;
  font-weight: 600;
  font-size: 0.78rem;
  letter-spacing: 0.11rem;
  text-transform: uppercase;
  cursor: pointer;
}
.gold { border: 0; background: #e5c99b; color: #1b2d1e; }
.gold-outline { border: 1px solid rgba(229, 201, 155, 0.6); background: transparent; color: #e5c99b; }

.scanning { position: relative; height: min(70vh, 32.5rem); border-radius: 1.5rem; overflow: hidden; background: #1b2d1e; }
.scanning img { width: 100%; height: 100%; object-fit: contain; }
.scanning-shade { position: absolute; inset: 0; display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 0.625rem; padding: 1.5rem; text-align: center; background: rgba(27, 45, 30, 0.65); color: #fff8ec; }
.scanning-shade h2 { margin: 0; font-family: 'Playfair Display', Georgia, serif; font-style: italic; font-weight: 600; font-size: 1.5rem; }
.scanning-shade p { margin: 0; font-size: 0.875rem; color: rgba(244, 238, 228, 0.8); }
.spin { width: 2.125rem; height: 2.125rem; border-radius: 50%; border: 3px solid rgba(229, 201, 155, 0.3); border-top-color: #e5c99b; animation: spin 0.8s linear infinite; }
@keyframes spin { to { transform: rotate(360deg); } }

.summary { flex-direction: row; align-items: center; gap: 1.25rem; }
.inspo { width: 7rem; height: 9rem; border-radius: 1rem; object-fit: cover; flex-shrink: 0; background: #fff; }
.summary-text { display: flex; flex-direction: column; gap: 0.5rem; }
.summary-title { margin: 0; font-family: 'Playfair Display', Georgia, serif; font-style: italic; font-weight: 600; font-size: 1.5rem; line-height: 1.25; color: #fff8ec; }
.counts { display: flex; flex-wrap: wrap; gap: 0.375rem; }
.count { padding: 0.25rem 0.625rem; border-radius: 999px; font-size: 0.72rem; font-weight: 600; letter-spacing: 0.04rem; color: #fff; }
.count.match { background: #2e6b3f; }
.count.close { background: #a9823f; }
.count.missing { background: #9a3426; }

.rows { display: flex; flex-direction: column; gap: 0.625rem; animation: rise 0.35s ease both; }
@keyframes rise { from { opacity: 0; transform: translateY(0.625rem); } to { opacity: 1; transform: none; } }
.row {
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto minmax(0, 1fr);
  gap: 0.75rem;
  align-items: center;
  padding: 0.75rem;
  border-radius: 1.125rem;
  background: rgba(251, 248, 243, 0.95);
  border: 1px solid #fff;
  border-left: 4px solid #2e6b3f;
  box-shadow: 0 0.375rem 1.125rem rgba(58, 46, 28, 0.07);
}
.row.close { border-left-color: #a9823f; }
.row.missing { border-left-color: #9a3426; }
.side { display: grid; grid-template-columns: 3.5rem 1fr; gap: 0.625rem; align-items: center; min-width: 0; }
.side > .side-text:only-child { grid-column: 1 / -1; }
.side-text { display: flex; flex-direction: column; gap: 0.15rem; min-width: 0; }
.small-label { font-size: 0.62rem; font-weight: 600; letter-spacing: 0.09rem; text-transform: uppercase; color: #968a7a; }
.small-label.match { color: #2e6b3f; }
.small-label.close { color: #a9823f; }
.small-label.missing { color: #9a3426; }
.name { font-family: 'Playfair Display', Georgia, serif; font-weight: 600; font-size: 0.95rem; line-height: 1.25; color: #1b2d1e; }
.note { font-size: 0.75rem; line-height: 1.4; color: #968a7a; }
.arrow { color: #c4b8a6; }
.check { align-self: flex-start; margin-top: 0.25rem; min-height: 2.125rem; padding: 0 0.75rem; border: 1px solid rgba(154, 52, 38, 0.35); border-radius: 0.75rem; background: transparent; font: inherit; font-size: 0.68rem; font-weight: 600; letter-spacing: 0.06rem; text-transform: uppercase; color: #9a3426; cursor: pointer; }

.actions { display: flex; flex-wrap: wrap; gap: 0.625rem; }
.dark, .outline {
  flex: 1;
  min-width: 10rem;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 0.5rem;
  min-height: 3.25rem;
  padding: 0 1.125rem;
  border-radius: 1rem;
  font: inherit;
  font-weight: 600;
  font-size: 0.78rem;
  letter-spacing: 0.1rem;
  text-transform: uppercase;
  cursor: pointer;
}
.dark { border: 0; background: linear-gradient(180deg, #2e4733, #1b2d1e); color: #f4eee4; }
.outline { border: 1px solid rgba(27, 45, 30, 0.2); background: transparent; color: #1b2d1e; }
.dark:disabled { opacity: 0.6; cursor: default; }
.error { margin: 0; padding: 0.75rem 0.875rem; border-left: 3px solid #9a3426; border-radius: 0.625rem; background: rgba(154, 52, 38, 0.08); color: #9a3426; font-size: 0.875rem; }
.light-error { background: rgba(255, 255, 255, 0.9); }
.done { margin: 0; padding: 0.75rem 0.875rem; border-left: 3px solid #2e6b3f; border-radius: 0.625rem; background: rgba(46, 107, 63, 0.1); color: #2e6b3f; font-weight: 500; font-size: 0.875rem; }

@media (max-width: 560px) {
  .row { grid-template-columns: 1fr; }
  .arrow { transform: rotate(90deg); justify-self: center; }
}

@media (min-width: 821px) {
  .look { max-width: 84rem; padding: 2rem 3.5rem 3.75rem; gap: 1.25rem; }
  .hero { padding: 2.5rem; }
  .summary { padding: 1.75rem 2.25rem; }
  .inspo { width: 9rem; height: 11.5rem; }
  .summary-title { font-size: 1.85rem; }
  .actions > * { flex: none; }
}
</style>
