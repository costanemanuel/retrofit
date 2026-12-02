<script setup>
// Capsule Audit — "analiza" garderobei. Două liste vin din interogările custom ale backend-ului:
//   GET /api/wardrobe/stats/most-worn  (JPQL: JOIN cu ținutele, GROUP BY piesă, ORDER BY COUNT)
//   GET /api/wardrobe/stats/never-worn (JPQL: piesele care NU apar în nicio ținută — NOT EXISTS)
// Restul (anotimpuri, categorii, paletă) se calculează în browser din garderobă.
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import AppIcon from '@/components/app/AppIcon.vue'
import GarmentTile from '@/components/app/GarmentTile.vue'
import { outfitsApi, statsApi, wardrobeApi } from '@/api'
import { photoUrl } from '@/lib/photo'
import {
  ALL_SEASON, CATEGORIES, SEASONS, itemCategory, itemColor, itemDetails, itemIcon, itemName, parseColors, parseSeasons
} from '@/lib/wardrobe'

const NEUTRALS = new Set([
  'Cream', 'Ivory White', 'Sand Beige', 'Camel', 'Taupe', 'Espresso Brown', 'Chocolate Brown',
  'Navy', 'Charcoal', 'Heather Grey', 'Black'
])

const router = useRouter()
const items = ref(null)
const outfits = ref([])
const mostWorn = ref([])
const neverWorn = ref([])
const error = ref('')

onMounted(async () => {
  try {
    const [w, o, m, n] = await Promise.all([wardrobeApi.list(), outfitsApi.list(), statsApi.mostWorn(5), statsApi.neverWorn()])
    items.value = w
    outfits.value = o
    mostWorn.value = m
    neverWorn.value = n
  } catch (e) {
    error.value = e.message || 'Could not load the audit.'
    items.value = items.value ?? []
  }
})

const stats = computed(() => {
  const list = items.value ?? []
  const total = list.length || 1
  const seasons = SEASONS.map((s) => ({
    label: s,
    count: list.filter((i) => (i.season || ALL_SEASON) === ALL_SEASON || parseSeasons(i.season).includes(s)).length
  }))
  const categories = CATEGORIES.map((c) => ({ ...c, count: list.filter((i) => itemCategory(i) === c.value).length }))

  const colorCount = new Map()
  let neutralPieces = 0
  for (const i of list) {
    const sw = parseColors(itemColor(i))
    if (sw[0] && NEUTRALS.has(sw[0].name)) neutralPieces++
    for (const s of sw) colorCount.set(s.name, { hex: s.hex, count: (colorCount.get(s.name)?.count ?? 0) + 1 })
  }
  const palette = [...colorCount.entries()].map(([name, v]) => ({ name, ...v })).sort((a, b) => b.count - a.count).slice(0, 8)

  return {
    seasons,
    categories,
    palette,
    total: list.length,
    wornPct: list.length ? Math.round(((list.length - neverWorn.value.length) / list.length) * 100) : 0,
    neutralPct: Math.round((neutralPieces / total) * 100),
    missing: categories.filter((c) => c.count === 0 && c.value !== 'One-pieces').map((c) => c.label),
    maxSeason: Math.max(1, ...seasons.map((s) => s.count)),
    maxCat: Math.max(1, ...categories.map((c) => c.count))
  }
})

function askStylist() {
  router.push({ path: '/stylist', query: { ask: 'Look at my wardrobe audit: what is missing and what should I buy next?' } })
}
</script>

<template>
  <div class="screen">
    <div v-if="!items" class="spinner"></div>
    <template v-else>
      <p v-if="error" class="error-text">{{ error }}</p>

      <section class="green-card">
        <p class="kicker light">Capsule audit</p>
        <h2 class="hero-title">Your wardrobe, in numbers</h2>
        <div class="summary">
          <div><span class="s-value">{{ stats.total }}</span><span class="s-label">pieces</span></div>
          <div><span class="s-value">{{ stats.wornPct }}%</span><span class="s-label">worn at least once</span></div>
          <div><span class="s-value">{{ outfits.length }}</span><span class="s-label">outfits logged</span></div>
        </div>
      </section>

      <div class="cards">
        <section class="glass-card block">
          <p class="kicker">Your hardest-working pieces</p>
          <p v-if="!mostWorn.length" class="hint">Log outfits in the journal to see which pieces you reach for most.</p>
          <div v-for="(w, idx) in mostWorn" :key="w.item.id" class="worn-row">
            <span class="rank">{{ idx + 1 }}</span>
            <div class="worn-tile">
              <GarmentTile :icon="itemIcon(w.item)" :swatches="parseColors(itemColor(w.item)).slice(0, 1)" size="sm" :photo="photoUrl(w.item)" />
            </div>
            <div class="worn-text">
              <span class="worn-name">{{ itemName(w.item) }}</span>
              <span v-if="itemDetails(w.item)" class="worn-details">{{ itemDetails(w.item) }}</span>
            </div>
            <span class="worn-count">{{ w.timesWorn }}×</span>
          </div>
        </section>

        <section class="glass-card block">
          <p class="kicker">Never worn · {{ neverWorn.length }}</p>
          <p v-if="!neverWorn.length" class="hint">Every piece has been worn at least once. Impeccable.</p>
          <template v-else>
            <div class="never">
              <div v-for="i in neverWorn" :key="i.id" class="never-item">
                <GarmentTile :icon="itemIcon(i)" :swatches="parseColors(itemColor(i)).slice(0, 1)" size="sm" :photo="photoUrl(i)" />
                <span class="small-name">{{ itemName(i) }}</span>
                <span v-if="itemDetails(i)" class="small-name gold">{{ itemDetails(i) }}</span>
              </div>
            </div>
            <p class="hint">Wear them this month, or let them go — a capsule keeps only what earns its place.</p>
          </template>
        </section>

        <section class="glass-card block">
          <p class="kicker">Season coverage</p>
          <div v-for="s in stats.seasons" :key="s.label" class="bar-row">
            <span class="bar-label">{{ s.label }}</span>
            <span class="bar-track"><span class="bar-fill" :style="{ width: `${(s.count / stats.maxSeason) * 100}%` }"></span></span>
            <span class="bar-value">{{ s.count }}</span>
          </div>
        </section>

        <section class="glass-card block">
          <p class="kicker">Category balance</p>
          <div v-for="c in stats.categories" :key="c.value" class="bar-row">
            <AppIcon :name="c.icon" :size="17" color="var(--ink)" />
            <span class="bar-label">{{ c.label }}</span>
            <span class="bar-track"><span class="bar-fill" :style="{ width: `${(c.count / stats.maxCat) * 100}%` }"></span></span>
            <span class="bar-value">{{ c.count }}</span>
          </div>
          <p v-if="stats.missing.length" class="hint">Missing: {{ stats.missing.join(', ') }}.</p>
        </section>

        <section class="glass-card block wide">
          <p class="kicker">Your palette · {{ stats.neutralPct }}% neutral base</p>
          <div class="palette">
            <div v-for="c in stats.palette" :key="c.name" class="palette-item">
              <span class="swatch" :style="{ backgroundColor: c.hex, width: '30px', height: '30px' }"></span>
              <span class="small-name">{{ c.name }}</span>
              <span class="palette-count">{{ c.count }}</span>
            </div>
          </div>
          <p class="hint">
            {{ stats.neutralPct >= 60
              ? 'A strong neutral foundation — everything combines easily.'
              : 'Add more neutrals (navy, camel, grey, cream) so more pieces combine with each other.' }}
          </p>
        </section>
      </div>

      <button class="gold-btn block ask" type="button" @click="askStylist">
        <AppIcon name="sparkle" :size="17" />Ask the stylist what to buy next
      </button>
    </template>
  </div>
</template>

<style scoped>
.hero-title { margin: 6px 0 0; font-family: var(--serif); font-style: italic; font-weight: 600; font-size: 28px; line-height: 1.25; color: #fff8ec; }
.summary { display: grid; grid-template-columns: repeat(3, 1fr); gap: 10px; margin-top: 16px; }
.summary div { display: flex; flex-direction: column; }
.s-value { font-family: var(--serif); font-style: italic; font-size: 30px; color: #fff8ec; }
.s-label { font-size: 11.5px; line-height: 1.3; color: rgba(244, 238, 228, 0.7); }
.cards { display: flex; flex-direction: column; gap: 16px; }
.block { display: flex; flex-direction: column; gap: 12px; }
.worn-row { display: flex; align-items: center; gap: 12px; }
.rank { width: 18px; font-family: var(--serif); font-style: italic; font-size: 20px; color: var(--gold-deep); }
.worn-tile { width: 48px; flex-shrink: 0; }
.worn-text { flex: 1; min-width: 0; display: flex; flex-direction: column; }
.worn-name { font-family: var(--serif); font-weight: 600; font-size: 15.5px; color: var(--ink); white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.worn-details { font-weight: 500; font-size: 11.5px; color: var(--gold-deep); margin-top: 1px; }
.worn-count { font-weight: 600; font-size: 14px; color: var(--ink); }
.never { display: flex; gap: 10px; overflow-x: auto; scrollbar-width: none; padding-bottom: 2px; }
.never::-webkit-scrollbar { display: none; }
.never-item { width: 70px; flex-shrink: 0; display: flex; flex-direction: column; gap: 4px; }
.small-name { font-size: 10.5px; line-height: 1.25; color: var(--text); text-align: center; overflow: hidden; display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; }
.small-name.gold { color: var(--gold-deep); -webkit-line-clamp: 1; }
.bar-row { display: flex; align-items: center; gap: 10px; }
.bar-label { width: 100px; flex-shrink: 0; font-size: 13.5px; color: var(--text); white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.bar-track { flex: 1; height: 7px; border-radius: 4px; background: rgba(27, 45, 30, 0.08); overflow: hidden; }
.bar-fill { display: block; height: 7px; border-radius: 4px; background: var(--ink); transition: width 0.6s ease; }
.bar-value { width: 26px; text-align: right; font-weight: 600; font-size: 13px; color: var(--text); }
.palette { display: flex; flex-wrap: wrap; gap: 12px; }
.palette-item { width: calc(25% - 9px); display: flex; flex-direction: column; align-items: center; gap: 4px; }
.palette-count { font-weight: 600; font-size: 11px; color: var(--muted); }

@media (min-width: 821px) {
  .hero-title { font-size: 40px; }
  .summary { max-width: 640px; }
  .s-value { font-size: 44px; }
  .s-label { font-size: 13px; }
  .cards { display: grid; grid-template-columns: repeat(2, 1fr); gap: 20px; align-items: start; }
  .wide { grid-column: 1 / -1; }
  .palette-item { width: 84px; }
  .never { flex-wrap: wrap; overflow: visible; }
  .never-item { width: 84px; }
  .ask { max-width: 420px; align-self: center; }
}
</style>
