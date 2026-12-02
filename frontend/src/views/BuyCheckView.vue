<script setup>
// "Should I buy it?" — în magazin: poză → AI recunoaște piesa → backend-ul o compară cu garderoba ta
// (dubluri, cu ce se potrivește, câte ținute noi, ce goluri umple, cost per wear) → scor și verdict.
// După: "I bought it" (intră în garderobă cu poză), "Save to wishlist" sau "Check another".
// Aceeași pagină pe PC și pe telefon; are stilurile ei.
import { computed, onMounted, ref } from 'vue'
import { RouterLink, useRouter } from 'vue-router'
import AppIcon from '@/components/app/AppIcon.vue'
import GarmentTile from '@/components/app/GarmentTile.vue'
import NextBestBuy from '@/components/app/NextBestBuy.vue'
import { takeBuyCheckDraft } from '@/lib/buyCheckDraft'
import { buyCheckApi, wardrobeApi, wishlistApi } from '@/api'
import { openFilePicker, photoUrl, takePhoto } from '@/lib/photo'
import {
  outfitsText,
  CATEGORIES, PALETTE, PATTERNS, SEASONS, formatColors, formatSeasons, garmentIcon, itemColor, itemIcon, itemName,
  parseColors, parseSeasons
} from '@/lib/wardrobe'

const router = useRouter()
const phase = ref('start') // start | scanning | result
const price = ref('')
const photo = ref(null) // { uri, mimeType, data }
const result = ref(null)
const error = ref('')
const busy = ref(false)
const done = ref('') // mesaj după "bought" / "saved"
const editing = ref(false)
const edit = ref(null) // copie a piesei, pentru corectări
const wishCount = ref(null)

onMounted(() => {
  wishlistApi.list().then((l) => (wishCount.value = l.length)).catch(() => {})
  // venit din „Next best buy” / „Recreate this look”: analizăm piesa direct, fără poză
  const draft = takeBuyCheckDraft()
  if (draft) analyzeDraft(draft)
})

async function analyzeDraft(piece) {
  photo.value = null
  phase.value = 'scanning'
  try {
    result.value = await buyCheckApi.analyze(piece, priceValue.value)
    phase.value = 'result'
  } catch (e) {
    error.value = e.message || 'Could not check this piece.'
    phase.value = 'start'
  }
}

const priceValue = computed(() => {
  const n = Number(String(price.value).replace(',', '.'))
  return Number.isFinite(n) && n > 0 ? n : null
})

// camera = true → "Take a photo" (camera pe telefon, camera web pe PC); altfel alegi o poză existentă
async function start(camera) {
  error.value = ''
  done.value = ''
  const picked = camera ? await takePhoto() : await openFilePicker()
  if (!picked) return
  photo.value = picked
  phase.value = 'scanning'
  try {
    result.value = await buyCheckApi.check({ mimeType: picked.mimeType, data: picked.data }, priceValue.value)
    phase.value = 'result'
  } catch (e) {
    error.value = e.message || 'Could not check this piece.'
    phase.value = 'start'
  }
}

function reset() {
  phase.value = 'start'
  result.value = null
  photo.value = null
  editing.value = false
  done.value = ''
  error.value = ''
}

// ---------- corectarea detaliilor + verificare din nou (fără poză, fără scanare) ----------
function openEdit() {
  const p = result.value.piece
  edit.value = { ...p, colors: parseColors(p.color), seasons: parseSeasons(p.season) }
  editing.value = true
}
function toggleColor(sw) {
  const list = edit.value.colors
  if (list.some((c) => c.hex === sw.hex)) edit.value.colors = list.filter((c) => c.hex !== sw.hex)
  else edit.value.colors = [...list, sw].slice(-3)
}
function toggleSeason(s) {
  const list = edit.value.seasons
  edit.value.seasons = list.includes(s) ? list.filter((x) => x !== s) : [...list, s]
}
async function recheck() {
  busy.value = true
  error.value = ''
  try {
    const { colors, seasons, ...rest } = edit.value
    const piece = { ...rest, color: formatColors(colors.length ? colors : [PALETTE[0]]), season: formatSeasons(seasons) }
    result.value = await buyCheckApi.analyze(piece, priceValue.value)
    editing.value = false
  } catch (e) {
    error.value = e.message || 'Could not check again.'
  } finally {
    busy.value = false
  }
}

// ---------- decizia ----------
async function bought() {
  busy.value = true
  error.value = ''
  try {
    const created = await wardrobeApi.create({ ...result.value.piece, price: priceValue.value })
    try {
      if (photo.value) await wardrobeApi.setPhoto(created.id, { mimeType: photo.value.mimeType, data: photo.value.data })
    } catch {
      /* piesa e salvată; poza se poate pune mai târziu */
    }
    done.value = `“${result.value.piece.customName}” is now in your wardrobe.`
  } catch (e) {
    error.value = e.message || 'Could not add it to your wardrobe.'
  } finally {
    busy.value = false
  }
}

async function saveToWishlist() {
  busy.value = true
  error.value = ''
  try {
    await wishlistApi.add({
      piece: result.value.piece,
      price: priceValue.value,
      score: result.value.score,
      verdict: result.value.verdict,
      photoData: photo.value?.data ?? null,
      photoMimeType: photo.value?.mimeType ?? null
    })
    wishCount.value = (wishCount.value ?? 0) + 1
    done.value = 'Saved to your wishlist.'
  } catch (e) {
    error.value = e.message || 'Could not save it.'
  } finally {
    busy.value = false
  }
}

const verdictLabel = { BUY: 'Buy it', THINK: 'Think twice', SKIP: 'Skip it' }
const candidateTile = computed(() => {
  const p = result.value?.piece
  return p ? { icon: garmentIcon(p.category, p.fit, p.customName), swatches: parseColors(p.color) } : null
})
const mainColourName = computed(() => parseColors(result.value?.piece?.color)[0]?.name ?? 'this colour')
const bestIsYours = computed(() => (result.value?.bestColours ?? []).some((c) => c.name === mainColourName.value))
const money = (n) => (n == null ? '' : Number(n).toLocaleString(undefined, { maximumFractionDigits: 2 }))
</script>

<template>
  <div class="buy">
    <!-- START -->
    <section v-if="phase === 'start'" class="hero">
      <p class="kicker light">In the shop</p>
      <h1 class="hero-title">Should I buy it?</h1>
      <p class="hero-text">
        Photograph a piece before you buy it. We check it against your wardrobe: duplicates, what it goes with,
        how many new outfits it creates and what it really costs per wear.
      </p>
      <label class="price">
        <span>Price (optional)</span>
        <span class="price-box">
          <input v-model="price" inputmode="decimal" placeholder="e.g. 349" />
          <span class="currency">lei</span>
        </span>
      </label>
      <div class="start-row">
        <button class="gold" type="button" @click="start(true)">
          <AppIcon name="camera" :size="18" />Take a photo
        </button>
        <button class="gold-outline" type="button" @click="start(false)">
          <AppIcon name="image" :size="18" />Choose a photo
        </button>
      </div>
      <p v-if="error" class="error light-error">{{ error }}</p>
      <RouterLink to="/wishlist" class="wish-link">
        <AppIcon name="heart" :size="16" />Wishlist{{ wishCount != null ? ` · ${wishCount}` : '' }}
      </RouterLink>
    </section>

    <!-- SCANNING -->
    <section v-else-if="phase === 'scanning'" class="scanning">
      <img v-if="photo" :src="photo.uri" alt="" />
      <div class="scanning-shade">
        <span class="spin"></span>
        <h2>Checking it against your wardrobe…</h2>
        <p>Recognising the piece, looking for duplicates and counting new outfits.</p>
      </div>
    </section>

    <!-- RESULT -->
    <template v-else-if="result">
      <section :class="['verdict', result.verdict.toLowerCase()]">
        <div class="verdict-top">
          <img v-if="photo" :src="photo.uri" alt="" class="verdict-photo" />
          <div v-else class="verdict-photo"><GarmentTile :icon="candidateTile.icon" :swatches="candidateTile.swatches" /></div>
          <div class="verdict-piece">
            <span class="piece-name">{{ result.piece.customName }}</span>
            <span class="piece-meta">{{ result.piece.category }} · {{ result.piece.fabric }} · {{ result.piece.fit }}</span>
            <span class="swatches">
              <span v-for="c in parseColors(result.piece.color)" :key="c.hex" class="swatch" :style="{ backgroundColor: c.hex }" :title="c.name"></span>
            </span>
            <button class="edit-link" type="button" @click="editing ? (editing = false) : openEdit()">
              {{ editing ? 'Cancel' : 'Not quite right? Edit details' }}
            </button>
          </div>
          <div class="score" :style="{ '--p': result.score }">
            <span class="score-num">{{ result.score }}</span>
            <span class="score-of">/100</span>
          </div>
        </div>
        <span class="badge">{{ verdictLabel[result.verdict] }}</span>
        <h2 class="headline">{{ result.headline }}</h2>
        <p class="advice">{{ result.advice }}</p>
        <ul class="reasons">
          <li v-for="r in result.reasons" :key="r">{{ r }}</li>
        </ul>
      </section>

      <!-- Corectarea detaliilor -->
      <section v-if="editing" class="panel">
        <p class="label">Category</p>
        <div class="chips">
          <button v-for="c in CATEGORIES" :key="c.value" type="button" :class="['chip', { on: edit.category === c.value }]" @click="edit.category = c.value">
            {{ c.label }}
          </button>
        </div>
        <p class="label">Colours (main first, up to 3)</p>
        <div class="palette">
          <button
            v-for="p in PALETTE"
            :key="p.hex"
            type="button"
            :title="p.name"
            :class="['dot', { on: edit.colors.some((c) => c.hex === p.hex) }]"
            :style="{ backgroundColor: p.hex }"
            @click="toggleColor(p)"
          ></button>
        </div>
        <p class="label">Pattern</p>
        <div class="chips">
          <button v-for="p in PATTERNS" :key="p" type="button" :class="['chip', { on: edit.pattern === p }]" @click="edit.pattern = p">{{ p }}</button>
        </div>
        <p class="label">Seasons (none = all year)</p>
        <div class="chips">
          <button v-for="s in SEASONS" :key="s" type="button" :class="['chip', { on: edit.seasons.includes(s) }]" @click="toggleSeason(s)">{{ s }}</button>
        </div>
        <button class="dark" type="button" :disabled="busy" @click="recheck">{{ busy ? 'Checking…' : 'Check again' }}</button>
      </section>

      <div class="grid">
        <!-- Dubluri -->
        <section v-if="result.similar.length" class="panel warn">
          <p class="label">Already in your wardrobe · {{ result.similar.length }}</p>
          <div class="tiles">
            <div v-for="i in result.similar" :key="i.id" class="tile">
              <GarmentTile :icon="itemIcon(i)" :swatches="parseColors(itemColor(i)).slice(0, 1)" :photo="photoUrl(i)" size="sm" />
              <span>{{ itemName(i) }}</span>
            </div>
          </div>
        </section>

        <!-- Potriviri -->
        <section class="panel">
          <p class="label">Goes with {{ result.matchCount }} of your pieces</p>
          <p v-if="!result.matches.length" class="muted">Nothing in your wardrobe combines well with it yet.</p>
          <div v-else class="tiles">
            <div v-for="i in result.matches" :key="i.id" class="tile">
              <GarmentTile :icon="itemIcon(i)" :swatches="parseColors(itemColor(i)).slice(0, 1)" :photo="photoUrl(i)" size="sm" />
              <span>{{ itemName(i) }}</span>
            </div>
          </div>
        </section>

        <!-- Ținute noi -->
        <section class="panel">
          <p class="label">{{ outfitsText(result.newOutfits, 'new complete outfit') }}</p>
          <p v-if="!result.exampleOutfits.length" class="muted">
            {{ ['Accessories', 'Activewear'].includes(result.piece.category) ? 'Accessories and activewear are not counted as full outfits.' : 'No full outfit (top + bottom + shoes) is possible with what you own yet.' }}
          </p>
          <div v-for="(o, idx) in result.exampleOutfits" :key="idx" class="outfit">
            <div class="tile new">
              <GarmentTile :icon="candidateTile.icon" :swatches="candidateTile.swatches" :photo="photo?.uri" size="sm" />
              <span>New</span>
            </div>
            <span class="plus">+</span>
            <template v-for="(i, k) in o" :key="i.id">
              <div class="tile">
                <GarmentTile :icon="itemIcon(i)" :swatches="parseColors(itemColor(i)).slice(0, 1)" :photo="photoUrl(i)" size="sm" />
                <span>{{ itemName(i) }}</span>
              </div>
              <span v-if="k < o.length - 1" class="plus">+</span>
            </template>
          </div>
        </section>

        <!-- Goluri + cost per wear -->
        <section v-if="result.gaps.length || result.costPerWear != null" class="panel">
          <template v-if="result.gaps.length">
            <p class="label">Fills a gap</p>
            <ul class="gaps">
              <li v-for="g in result.gaps" :key="g">{{ g }}</li>
            </ul>
          </template>
          <template v-if="result.costPerWear != null">
            <p class="label">Cost per wear</p>
            <p class="cpw"><strong>≈ {{ money(result.costPerWear) }} lei</strong> per wear</p>
            <p class="muted">If you wear it about {{ result.wearsPerYear }} times in a year ({{ money(result.price) }} lei ÷ {{ result.wearsPerYear }}).</p>
          </template>
        </section>
        <!-- Regulile din Rules of Fashion -->
        <section v-if="result.rules?.length" class="panel">
          <p class="label">Rules of fashion check</p>
          <ul class="rules">
            <li v-for="r in result.rules" :key="r.rule + r.text" :class="r.status.toLowerCase()">
              <span class="mark">{{ r.status === 'PASS' ? '✓' : r.status === 'FAIL' ? '✕' : '•' }}</span>
              <span><strong>{{ r.rule }}</strong> — {{ r.text }}</span>
            </li>
          </ul>
        </section>

        <!-- Cea mai bună culoare -->
        <section v-if="result.bestColours?.length" class="panel">
          <p class="label">Best colour for your wardrobe</p>
          <p class="muted">
            {{ bestIsYours ? 'The colour you picked is already one of the best.' : `${result.bestColours[0].name} would work better than ${mainColourName}.` }}
          </p>
          <div class="colours">
            <div v-for="(c, i) in result.bestColours" :key="c.name" :class="['colour', { top: i === 0 }]">
              <span class="colour-dot" :style="{ backgroundColor: c.hex }"></span>
              <span class="colour-name">{{ c.name }}</span>
              <span class="colour-meta">{{ c.score }}/100 · {{ outfitsText(c.newOutfits, 'outfit').toLowerCase() }}</span>
            </div>
          </div>
        </section>

        <!-- Alternative mai bune, fiecare cu culoarea recomandată -->
        <section v-if="result.alternatives?.length" class="panel tip">
          <p class="label">{{ result.verdict === 'BUY' ? 'Also worth adding later' : 'Look for this instead' }}</p>
          <div class="alts">
            <div v-for="a in result.alternatives" :key="a.label" class="alt">
              <GarmentTile :icon="garmentIcon(result.piece.category, a.label, a.label)" :swatches="[{ name: a.colour, hex: a.hex }]" size="sm" />
              <div class="alt-info">
                <span class="alt-name">{{ a.label }} in {{ a.colour }}</span>
                <span class="alt-meta">{{ a.score }}/100 · {{ outfitsText(a.newOutfits).toLowerCase() }}</span>
                <span class="alt-why">{{ a.why }}</span>
              </div>
            </div>
          </div>
        </section>

        <!-- Ce mai lipsește din garderobă -->
        <section v-if="result.suggestions?.length" class="panel">
          <p class="label">Also missing from your wardrobe</p>
          <ul class="gaps">
            <li v-for="s in result.suggestions" :key="s">{{ s }}</li>
          </ul>
        </section>
      </div>

      <p v-if="error" class="error">{{ error }}</p>
      <p v-if="done" class="done">{{ done }}</p>
      <div class="actions sticky-actions">
        <button v-if="!done" class="dark" type="button" :disabled="busy" @click="bought">I bought it</button>
        <button v-if="!done" class="outline" type="button" :disabled="busy" @click="saveToWishlist">
          <AppIcon name="heart" :size="16" />Save to wishlist
        </button>
        <button v-if="done" class="dark" type="button" @click="router.push(done.startsWith('Saved') ? '/wishlist' : '/wardrobe')">
          {{ done.startsWith('Saved') ? 'Open wishlist' : 'Open wardrobe' }}
        </button>
        <button class="outline" type="button" @click="reset">Check another piece</button>
      </div>
    </template>

    <!-- „Your next best buy”: ce ar merita cumpărat, calculat din garderoba ta -->
    <NextBestBuy v-if="phase === 'start'" :limit="3" :on-check="analyzeDraft" />
  </div>
</template>

<style scoped>
.buy {
  max-width: 61.25rem;
  margin: 0 auto;
  padding: 0.75rem 1.25rem 3.75rem;
  display: flex;
  flex-direction: column;
  gap: 1rem;
  font-family: 'Inter', system-ui, sans-serif;
  color: #4a4033;
  box-sizing: border-box;
}
.buy * { box-sizing: border-box; }
.kicker { margin: 0; font-size: 0.6562rem; font-weight: 500; letter-spacing: 0.1625rem; text-transform: uppercase; color: #7a6048; }
.kicker.light { color: #e5c99b; }

/* start */
.hero {
  border-radius: 1.625rem;
  padding: 1.625rem 1.375rem;
  background: linear-gradient(135deg, #2e4b35 0%, #1b2d1e 60%, #132119 100%);
  box-shadow: 0 0.75rem 1.875rem rgba(19, 33, 25, 0.3);
  color: #f4eee4;
  display: flex;
  flex-direction: column;
  gap: 0.75rem;
}
.hero-title { margin: 0; font-family: 'Playfair Display', Georgia, serif; font-style: italic; font-weight: 600; font-size: clamp(2.125rem, 7vw, 3.25rem); line-height: 1.1; color: #fff8ec; }
.hero-text { margin: 0; font-size: 0.9375rem; line-height: 1.6; color: rgba(244, 238, 228, 0.82); max-width: 38.75rem; }
.price { display: flex; flex-direction: column; gap: 0.375rem; font-size: 0.6875rem; font-weight: 600; letter-spacing: 0.1rem; text-transform: uppercase; color: rgba(244, 238, 228, 0.7); max-width: 16.25rem; }
.price-box { display: flex; align-items: center; border: 0.0625rem solid rgba(229, 201, 155, 0.4); border-radius: 0.875rem; background: rgba(255, 248, 236, 0.08); }
.price-box input { flex: 1; min-width: 0; border: 0; outline: 0; background: transparent; padding: 0.75rem 0.875rem; font: inherit; font-size: 1rem; letter-spacing: 0; text-transform: none; color: #fff8ec; }
.price-box input::placeholder { color: rgba(244, 238, 228, 0.4); }
.currency { padding-right: 0.875rem; letter-spacing: 0; text-transform: none; font-weight: 500; font-size: 0.875rem; }
.gold {
  align-self: flex-start;
  display: inline-flex;
  align-items: center;
  gap: 0.5rem;
  min-height: 3.125rem;
  padding: 0 1.5rem;
  margin-top: 0.25rem;
  border: 0;
  border-radius: 62.4375rem;
  background: #e5c99b;
  color: #1b2d1e;
  font: inherit;
  font-weight: 600;
  font-size: 0.7812rem;
  letter-spacing: 0.1125rem;
  text-transform: uppercase;
  cursor: pointer;
}
.start-row { display: flex; flex-wrap: wrap; gap: 0.625rem; margin-top: 0.25rem; }
.start-row .gold { margin-top: 0; }
.gold-outline {
  display: inline-flex;
  align-items: center;
  gap: 0.5rem;
  min-height: 3.125rem;
  padding: 0 1.5rem;
  border: 0.0625rem solid rgba(229, 201, 155, 0.6);
  border-radius: 62.4375rem;
  background: transparent;
  color: #e5c99b;
  font: inherit;
  font-weight: 600;
  font-size: 0.7812rem;
  letter-spacing: 0.1125rem;
  text-transform: uppercase;
  cursor: pointer;
}
.wish-link { align-self: flex-start; display: inline-flex; align-items: center; gap: 0.375rem; font-size: 0.8438rem; font-weight: 500; color: #e5c99b; text-decoration: none; }

/* scanning */
.scanning { position: relative; height: min(70vh, 32.5rem); border-radius: 1.5rem; overflow: hidden; background: #1b2d1e; }
.scanning img { width: 100%; height: 100%; object-fit: cover; }
.scanning-shade { position: absolute; inset: 0; display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 0.625rem; padding: 1.5rem; text-align: center; background: rgba(27, 45, 30, 0.65); color: #fff8ec; }
.scanning-shade h2 { margin: 0; font-family: 'Playfair Display', Georgia, serif; font-style: italic; font-weight: 600; font-size: 1.5rem; }
.scanning-shade p { margin: 0; font-size: 0.875rem; color: rgba(244, 238, 228, 0.8); }
.spin { width: 2.125rem; height: 2.125rem; border-radius: 50%; border: 0.1875rem solid rgba(229, 201, 155, 0.3); border-top-color: #e5c99b; animation: spin 0.8s linear infinite; }
@keyframes spin { to { transform: rotate(360deg); } }

/* verdict */
.verdict {
  --accent: #2e6b3f;
  border-radius: 1.625rem;
  padding: 1.25rem;
  background: #fbf8f3;
  border: 0.0625rem solid #fff;
  border-top: 0.3125rem solid var(--accent);
  box-shadow: 0 0.75rem 1.875rem rgba(58, 46, 28, 0.1);
  display: flex;
  flex-direction: column;
  gap: 0.625rem;
  animation: rise 0.35s ease both;
}
.verdict.think { --accent: #a9823f; }
.verdict.skip { --accent: #9a3426; }
@keyframes rise { from { opacity: 0; transform: translateY(0.625rem); } to { opacity: 1; transform: none; } }
.verdict-top { display: grid; grid-template-columns: 5.25rem 1fr auto; gap: 0.875rem; align-items: center; }
.verdict-photo { width: 5.25rem; height: 5.25rem; border-radius: 1rem; object-fit: cover; }
.verdict-piece { display: flex; flex-direction: column; gap: 0.1875rem; min-width: 0; }
.piece-name { font-family: 'Playfair Display', Georgia, serif; font-weight: 600; font-size: 1.125rem; line-height: 1.25; color: #1b2d1e; }
.piece-meta { font-size: 0.7812rem; color: #968a7a; }
.swatches { display: flex; gap: 0.3125rem; margin-top: 0.125rem; }
.swatch { width: 0.9375rem; height: 0.9375rem; border-radius: 50%; border: 0.0625rem solid rgba(0, 0, 0, 0.12); }
.edit-link { align-self: flex-start; margin-top: 0.25rem; padding: 0; border: 0; background: none; font: inherit; font-size: 0.7812rem; font-weight: 600; color: #1b2d1e; text-decoration: underline; cursor: pointer; }
.score {
  --p: 50;
  width: 4.75rem;
  height: 4.75rem;
  border-radius: 50%;
  display: grid;
  place-items: center;
  align-content: center;
  background: radial-gradient(closest-side, #fbf8f3 78%, transparent 80%), conic-gradient(var(--accent) calc(var(--p) * 1%), rgba(27, 45, 30, 0.1) 0);
}
.score-num { font-family: 'Playfair Display', Georgia, serif; font-weight: 600; font-size: 1.625rem; line-height: 1; color: #1b2d1e; }
.score-of { font-size: 0.625rem; color: #968a7a; }
.badge { align-self: flex-start; padding: 0.3125rem 0.75rem; border-radius: 62.4375rem; background: var(--accent); color: #fff; font-size: 0.6875rem; font-weight: 600; letter-spacing: 0.1rem; text-transform: uppercase; }
.headline { margin: 0; font-family: 'Playfair Display', Georgia, serif; font-style: italic; font-weight: 600; font-size: 1.625rem; color: #1b2d1e; }
.advice { margin: 0; font-family: 'Playfair Display', Georgia, serif; font-size: 1.0312rem; line-height: 1.55; color: #4a4033; }
.reasons { margin: 0.25rem 0 0; padding-left: 1.125rem; display: flex; flex-direction: column; gap: 0.25rem; font-size: 0.875rem; line-height: 1.45; }

/* panels */
.grid { display: flex; flex-direction: column; gap: 0.875rem; }
.panel { border-radius: 1.25rem; padding: 1rem; background: rgba(251, 248, 243, 0.92); border: 0.0625rem solid #fff; box-shadow: 0 0.375rem 1.125rem rgba(58, 46, 28, 0.07); display: flex; flex-direction: column; gap: 0.625rem; }
.panel.warn { border-left: 0.25rem solid #9a3426; }
.panel.tip { border-left: 0.25rem solid #a9823f; }
.rules { margin: 0; padding: 0; list-style: none; display: flex; flex-direction: column; gap: 0.5rem; font-size: 0.8438rem; line-height: 1.45; }
.rules li { display: grid; grid-template-columns: 1.375rem 1fr; gap: 0.375rem; }
.rules strong { font-weight: 600; color: #1b2d1e; }
.mark { width: 1.25rem; height: 1.25rem; border-radius: 50%; display: grid; place-items: center; font-size: 0.6875rem; font-weight: 700; color: #fff; background: #a9823f; }
.rules .pass .mark { background: #2e6b3f; }
.rules .fail .mark { background: #9a3426; }
.colours { display: flex; flex-wrap: wrap; gap: 0.625rem; }
.colour { display: flex; flex-direction: column; align-items: center; gap: 0.25rem; min-width: 6rem; padding: 0.625rem; border-radius: 0.875rem; background: #fff; border: 0.0625rem solid rgba(27, 45, 30, 0.08); text-align: center; }
.colour.top { border: 0.125rem solid #2e6b3f; }
.colour-dot { width: 2.125rem; height: 2.125rem; border-radius: 50%; border: 0.0625rem solid rgba(0, 0, 0, 0.12); }
.colour-name { font-size: 0.7812rem; font-weight: 600; color: #1b2d1e; }
.colour-meta { font-size: 0.6875rem; color: #968a7a; }
.alts { display: flex; flex-direction: column; gap: 0.625rem; }
.alt { display: grid; grid-template-columns: 4.375rem 1fr; gap: 0.75rem; align-items: center; padding: 0.5rem; border-radius: 0.875rem; background: #fff; }
.alt-info { display: flex; flex-direction: column; gap: 0.125rem; min-width: 0; }
.alt-name { font-family: 'Playfair Display', Georgia, serif; font-weight: 600; font-size: 0.9688rem; color: #1b2d1e; }
.alt-meta { font-size: 0.75rem; font-weight: 600; color: #a9823f; }
.alt-why { font-size: 0.7812rem; color: #968a7a; }
.label { margin: 0; font-size: 0.6875rem; font-weight: 600; letter-spacing: 0.1rem; text-transform: uppercase; color: #7a6048; }
.muted { margin: 0; font-size: 0.8438rem; line-height: 1.5; color: #968a7a; }
.tiles { display: flex; gap: 0.625rem; overflow-x: auto; padding-bottom: 0.125rem; scrollbar-width: none; }
.tiles::-webkit-scrollbar { display: none; }
.tile { width: 4.375rem; flex-shrink: 0; display: flex; flex-direction: column; gap: 0.25rem; text-align: center; font-size: 0.6562rem; line-height: 1.25; color: #4a4033; }
.tile span { overflow: hidden; display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; }
.tile.new span { font-weight: 600; color: #a9823f; }
.outfit { display: flex; align-items: flex-start; gap: 0.375rem; padding: 0.625rem; border-radius: 0.875rem; background: #fff; overflow-x: auto; }
.plus { align-self: center; margin-top: -1rem; font-size: 1.125rem; color: #c4b8a6; }
.gaps { margin: 0; padding-left: 1.125rem; font-size: 0.875rem; line-height: 1.5; }
.cpw { margin: 0; font-size: 0.9375rem; color: #1b2d1e; }
.cpw strong { font-family: 'Playfair Display', Georgia, serif; font-size: 1.375rem; }

/* edit */
.chips { display: flex; flex-wrap: wrap; gap: 0.375rem; }
.chip { height: 2.125rem; padding: 0 0.75rem; border-radius: 62.4375rem; border: 0.0625rem solid rgba(27, 45, 30, 0.12); background: #fff; font: inherit; font-size: 0.7812rem; font-weight: 500; color: #4a4033; cursor: pointer; }
.chip.on { background: #1b2d1e; border-color: #1b2d1e; color: #f4eee4; }
.palette { display: flex; flex-wrap: wrap; gap: 0.5rem; }
.dot { width: 1.875rem; height: 1.875rem; border-radius: 50%; border: 0.0625rem solid rgba(0, 0, 0, 0.15); cursor: pointer; outline-offset: 0.1875rem; }
.dot.on { outline: 0.125rem solid #1b2d1e; }

/* actions */
.actions { display: flex; flex-wrap: wrap; gap: 0.625rem; }
/* pe telefon butoanele rezultatului stau fixe jos (nu mai trebuie să derulezi tot rezultatul ca să le găsești) */
@media (max-width: 820px) {
  .sticky-actions {
    position: sticky;
    bottom: 0;
    z-index: 20;
    margin: 0 -1.25rem -3.75rem;
    padding: 0.75rem 1.25rem calc(0.75rem + env(safe-area-inset-bottom));
    background: linear-gradient(180deg, rgba(244, 238, 228, 0) 0%, rgba(244, 238, 228, 0.96) 22%, #f4eee4 100%);
  }
  .sticky-actions .dark, .sticky-actions .outline { min-width: 0; min-height: 3rem; font-size: 0.72rem; letter-spacing: 0.06rem; }
  .sticky-actions .outline { background: #fbf8f3; }
}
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
  font-size: 0.7812rem;
  letter-spacing: 0.1rem;
  text-transform: uppercase;
  cursor: pointer;
}
.dark { border: 0; background: linear-gradient(180deg, #2e4733, #1b2d1e); color: #f4eee4; }
.dark:disabled, .outline:disabled { opacity: 0.6; cursor: default; }
.outline { border: 0.0625rem solid rgba(27, 45, 30, 0.2); background: transparent; color: #1b2d1e; }
.panel .dark { flex: none; align-self: flex-start; }
.error { margin: 0; padding: 0.75rem 0.875rem; border-left: 0.1875rem solid #9a3426; border-radius: 0.625rem; background: rgba(154, 52, 38, 0.08); color: #9a3426; font-size: 0.875rem; }
.light-error { background: rgba(255, 255, 255, 0.9); }
.done { margin: 0; padding: 0.75rem 0.875rem; border-left: 0.1875rem solid #2e6b3f; border-radius: 0.625rem; background: rgba(46, 107, 63, 0.1); color: #2e6b3f; font-weight: 500; font-size: 0.875rem; }

@media (min-width: 821px) {
  .buy { max-width: 110rem; padding: 2rem 3.5rem 3.75rem; gap: 1.25rem; }
  .hero { padding: 2.5rem; }
  .verdict { padding: 1.75rem; }
  .verdict-top { grid-template-columns: 6.875rem 1fr auto; }
  .verdict-photo { width: 6.875rem; height: 6.875rem; }
  .score { width: 6rem; height: 6rem; }
  .score-num { font-size: 2rem; }
  /* două coloane "zidărie": fiecare panou se așază sub cel de deasupra, fără goluri între rânduri */
  .grid { display: block; columns: 2; column-gap: 0.875rem; }
  .grid > .panel { break-inside: avoid; margin-bottom: 0.875rem; }
  .actions > * { flex: none; }
}

@media (min-width: 1300px) {
  .grid { columns: 3; }
}
</style>
