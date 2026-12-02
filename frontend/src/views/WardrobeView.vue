<script setup>
// My Wardrobe — ca în aplicație: GET /api/wardrobe o dată, apoi căutarea și filtrele merg direct în browser
// (instant, fără cereri în plus). Grilă cu 2 coloane pe telefon, până la 5 pe PC.
// Fiecare piesă: desenul ei colorat sau poza reală. Click = deschide / editează.
import { computed, onMounted, ref } from 'vue'
import { RouterLink, useRouter } from 'vue-router'
import AppIcon from '@/components/app/AppIcon.vue'
import GarmentTile from '@/components/app/GarmentTile.vue'
import { cachedWardrobe, wardrobeApi } from '@/api'
import { confirmDialog, alertDialog } from '@/lib/dialog'
import { photoUrl } from '@/lib/photo'
import {
  CATEGORIES, SEASONS, categoryLabel, itemCategory, itemColor, itemDetails, itemFabric, itemIcon, itemName,
  matchesSeason, parseColors
} from '@/lib/wardrobe'

const router = useRouter()

const TOOLS = [
  { to: '/today', icon: 'calendar', label: 'Today' },
  { to: '/buy-check', icon: 'bag', label: 'Should I buy it?' },
  { to: '/wishlist', icon: 'heart', label: 'Wishlist' },
  { to: '/insights', icon: 'chart', label: 'Insights' },
  { to: '/recreate', icon: 'image', label: 'Recreate a look' },
  { to: '/journal', icon: 'history', label: 'Outfit journal' },
  { to: '/audit', icon: 'sliders', label: 'Capsule audit' }
]
const items = ref(cachedWardrobe() ?? [])
const loading = ref(cachedWardrobe() === null)
const error = ref('')
const query = ref('')
const category = ref(null)
const season = ref(null)
const showFilters = ref(false)

async function load() {
  try {
    error.value = ''
    items.value = await wardrobeApi.list()
  } catch (e) {
    error.value = e.message || 'Could not load your wardrobe.'
  } finally {
    loading.value = false
  }
}
onMounted(load)

const filtered = computed(() => {
  const q = query.value.trim().toLowerCase()
  return items.value
    .filter((i) => !category.value || itemCategory(i) === category.value)
    .filter((i) => matchesSeason(i, season.value))
    .filter((i) => {
      if (!q) return true
      return [itemName(i), itemColor(i), itemFabric(i), i.fit, i.notes, categoryLabel(itemCategory(i))]
        .join(' ')
        .toLowerCase()
        .includes(q)
    })
})

// Doar categoriile pe care le ai, în ordinea din formular
const ownedCategories = computed(() => CATEGORIES.filter((c) => items.value.some((i) => itemCategory(i) === c.value)))

// --- Garderoba demo (piese marcate SAMPLE) ---
const sampleCount = computed(() => items.value.filter((i) => i.sample).length)
const sampleBusy = ref(false)
async function addSample() {
  sampleBusy.value = true
  try {
    await wardrobeApi.addSample()
    await load()
  } catch (e) {
    alertDialog({ title: 'Could not add the sample wardrobe', message: e.message || 'Try again.' })
  } finally {
    sampleBusy.value = false
  }
}
async function removeSamples() {
  const ok = await confirmDialog({
    title: 'Remove sample pieces?',
    message: `The ${sampleCount.value} pieces marked SAMPLE will be removed. Your own pieces stay.`,
    confirmLabel: 'Remove samples',
    danger: true
  })
  if (!ok) return
  sampleBusy.value = true
  try {
    await wardrobeApi.removeSample()
    await load()
  } catch (e) {
    alertDialog({ title: 'Could not remove the samples', message: e.message || 'Try again.' })
  } finally {
    sampleBusy.value = false
  }
}

async function remove(item) {
  const ok = await confirmDialog({
    title: 'Delete piece?',
    message: `“${itemName(item)}” will be removed from your wardrobe.`,
    confirmLabel: 'Delete',
    danger: true
  })
  if (!ok) return
  const before = items.value
  items.value = items.value.filter((i) => i.id !== item.id) // dispare imediat (optimist)
  try {
    await wardrobeApi.remove(item.id)
  } catch (e) {
    items.value = before
    alertDialog({ title: 'Could not delete', message: e.message || 'Try again.' })
  }
}
</script>

<template>
  <div class="screen">
    <section class="green-card hero">
      <div class="hero-text">
        <p class="kicker light">Private archive · Digital closet</p>
        <h1 class="hero-title">My Wardrobe</h1>
        <p class="on-green-soft hero-meta">
          {{ items.length }} {{ items.length === 1 ? 'piece' : 'pieces' }} · {{ ownedCategories.length }}
          {{ ownedCategories.length === 1 ? 'category' : 'categories' }}
        </p>
      </div>
      <div class="hero-actions">
        <button class="gold-btn" type="button" @click="router.push('/item/new')">
          <AppIcon name="plus" :size="17" />Add piece
        </button>
        <button class="hero-link gold" type="button" @click="router.push('/add-pieces')">
          <AppIcon name="sparkle" :size="17" />Scan with AI
        </button>
      </div>
    </section>

    <!-- uneltele garderobei: un rând care se derulează orizontal, ca hainele să apară imediat -->
    <nav class="tools" aria-label="Wardrobe tools">
      <RouterLink v-for="t in TOOLS" :key="t.to" :to="t.to" class="tool">
        <span class="tool-icon"><AppIcon :name="t.icon" :size="20" /></span>
        <span class="tool-label">{{ t.label }}</span>
      </RouterLink>
    </nav>

    <div class="toolbar">
      <div class="search">
        <AppIcon name="search" :size="18" color="var(--muted)" />
        <input v-model="query" type="search" :placeholder="`Search ${items.length} pieces`" />
        <button v-if="query" class="clear" type="button" aria-label="Clear" @click="query = ''">
          <AppIcon name="close" :size="16" color="var(--muted)" />
        </button>
      </div>
      <button :class="['icon-btn', { filled: showFilters }]" type="button" aria-label="Filters" @click="showFilters = !showFilters">
        <AppIcon name="sliders" :size="20" />
        <span v-if="season" class="badge"></span>
      </button>
    </div>

    <div v-if="showFilters" class="stack" style="gap: 10px">
      <p class="eyebrow">Season</p>
      <div class="wrap">
        <button :class="['chip', { active: !season }]" type="button" @click="season = null">Any</button>
        <button v-for="s in SEASONS" :key="s" :class="['chip', { active: season === s }]" type="button" @click="season = season === s ? null : s">
          {{ s }}
        </button>
      </div>
    </div>

    <div v-if="ownedCategories.length > 1" class="chip-row">
      <button :class="['chip', { active: !category }]" type="button" @click="category = null">All</button>
      <button
        v-for="c in ownedCategories"
        :key="c.value"
        :class="['chip', { active: category === c.value }]"
        type="button"
        @click="category = category === c.value ? null : c.value"
      >
        <AppIcon :name="c.icon" :size="16" />{{ c.label }}
      </button>
    </div>

    <!-- garderoba demo: se vede clar și se scoate dintr-o apăsare -->
    <div v-if="sampleCount" class="sample-banner">
      <div class="sample-text">
        <span class="sample-title">You're trying the sample wardrobe</span>
        <span class="sample-sub">{{ sampleCount }} pieces are marked SAMPLE. Add your own clothes, then remove them.</span>
      </div>
      <div class="sample-actions">
        <button class="sample-add" type="button" @click="router.push('/add-pieces')">Add mine</button>
        <button class="sample-remove" type="button" :disabled="sampleBusy" @click="removeSamples">{{ sampleBusy ? 'Removing…' : 'Remove samples' }}</button>
      </div>
    </div>

    <p v-if="error" class="error-text">{{ error }}</p>
    <div v-if="loading" class="spinner"></div>

    <div v-else-if="filtered.length" class="grid">
      <div v-for="item in filtered" :key="item.id" class="card">
        <RouterLink :to="`/item/${item.id}`" class="card-link">
          <GarmentTile :icon="itemIcon(item)" :swatches="parseColors(itemColor(item))" :photo="photoUrl(item)" />
          <span class="card-text">
            <span class="card-name">{{ itemName(item) }}</span>
            <span class="card-details">{{ itemDetails(item) || categoryLabel(itemCategory(item)) }}</span>
            <span v-if="item.inLaundry" class="laundry">In the laundry</span>
          </span>
          <span v-if="item.sample" class="sample-tag">Sample</span>
        </RouterLink>
        <button class="delete" type="button" aria-label="Delete" @click="remove(item)">
          <AppIcon name="trash" :size="16" />
        </button>
      </div>
    </div>

    <div v-else class="empty">
      <AppIcon name="hanger" :size="44" color="var(--muted)" />
      <h2 class="title-md">{{ items.length ? 'Nothing matches' : 'Your wardrobe is empty' }}</h2>
      <p class="hint">
        {{ items.length ? 'Try another search or clear the filters.' : 'Photograph your clothes (several at once works too), or explore RetroFIT with a sample wardrobe first.' }}
      </p>
      <template v-if="!items.length">
        <button class="btn btn-primary" type="button" @click="router.push('/add-pieces')">
          <AppIcon name="camera" :size="18" />Add your clothes
        </button>
        <button class="btn empty-sample" type="button" :disabled="sampleBusy" @click="addSample">
          {{ sampleBusy ? 'Adding…' : 'Or try a sample wardrobe' }}
        </button>
        <p class="hint small">26 classic pieces, marked SAMPLE. Remove them with one tap.</p>
      </template>
    </div>
  </div>
</template>

<style scoped>
.laundry { align-self: flex-start; margin-top: 2px; padding: 2px 8px; border-radius: 999px; background: rgba(83, 104, 120, 0.16); color: #3d5566; font-size: 11px; font-weight: 600; }
.hero-title { margin: 6px 0 0; font-family: var(--serif); font-style: italic; font-weight: 600; font-size: 34px; line-height: 1.25; color: #fff8ec; }
.hero-meta { margin: 0; font-size: 13.5px; }
.hero-actions { display: flex; gap: 10px; margin-top: 16px; }
.hero-actions > * { flex: 1; margin: 0; padding: 0 12px; height: 48px; white-space: nowrap; }

.tools {
  display: flex;
  gap: 10px;
  margin: -6px calc(-1 * var(--page-x)) 0;
  padding: 2px var(--page-x) 6px;
  overflow-x: auto;
  scroll-snap-type: x proximity;
  scroll-padding-inline: var(--page-x); /* primul card nu se mai lipește de marginea ecranului */
  scrollbar-width: none;
}
.tools::-webkit-scrollbar { display: none; }
.tool {
  flex: 0 0 auto;
  width: 84px;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 7px;
  padding: 12px 6px 10px;
  border-radius: 18px;
  background: rgba(251, 248, 243, 0.95);
  border: 1px solid #fff;
  box-shadow: 0 4px 14px rgba(58, 46, 28, 0.07);
  scroll-snap-align: start;
  text-align: center;
  transition: transform 0.15s;
}
.tool:active { transform: scale(0.96); }
.tool-icon { width: 40px; height: 40px; border-radius: 13px; display: grid; place-items: center; background: linear-gradient(135deg, #2e4b35, #1b2d1e); color: var(--gold-light); }
.tool-label { font-size: 11.5px; font-weight: 600; line-height: 1.25; color: var(--ink); }

.toolbar { display: flex; align-items: center; gap: 10px; }
.search {
  flex: 1;
  display: flex;
  align-items: center;
  gap: 10px;
  height: 46px;
  padding: 0 16px;
  background: var(--surface);
  border: 1px solid var(--line);
  border-radius: 999px;
}
.search:focus-within { border-color: var(--line-strong); background: #fff; }
.search input { flex: 1; min-width: 0; border: 0; outline: 0; background: transparent; font: inherit; font-size: 15px; color: var(--text); }
.search input::-webkit-search-cancel-button { display: none; }
.clear { border: 0; background: none; padding: 4px; cursor: pointer; display: grid; }
.badge { position: absolute; top: 8px; right: 9px; width: 7px; height: 7px; border-radius: 50%; background: var(--gold); }
.wrap { display: flex; flex-wrap: wrap; gap: 8px; }

.grid { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 18px 12px; }
.card { position: relative; }
.card-link { display: flex; flex-direction: column; gap: 10px; transition: transform 0.15s; }
.card-link:active { transform: scale(0.98); opacity: 0.85; }
.card-text { display: flex; flex-direction: column; gap: 2px; padding: 0 2px; min-width: 0; }
.card-name { font-family: var(--serif); font-weight: 600; font-size: 15.5px; color: var(--ink); white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.card-details { font-size: 12.5px; color: var(--muted); white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.delete {
  position: absolute;
  top: 8px;
  right: 8px;
  width: 34px;
  height: 34px;
  border-radius: 50%;
  border: 0;
  display: none;
  place-items: center;
  background: rgba(251, 248, 243, 0.92);
  color: var(--danger);
  cursor: pointer;
  box-shadow: 0 4px 10px rgba(58, 46, 28, 0.12);
}

.empty { display: flex; flex-direction: column; align-items: center; gap: 10px; padding: 56px 16px; text-align: center; }

@media (min-width: 821px) {
  .hero { display: grid; grid-template-columns: 1fr 380px; gap: 30px; align-items: center; }
  .hero-title { font-size: 46px; }
  .hero-actions { margin-top: 0; }
  .tools { margin: 0; padding: 2px 0 6px; flex-wrap: wrap; }
  .toolbar { max-width: 640px; }
  .grid { grid-template-columns: repeat(auto-fill, minmax(190px, 1fr)); gap: 26px 20px; }
  .card:hover .delete { display: grid; }
  .card-link:hover :deep(.tile) { box-shadow: 0 10px 24px rgba(58, 46, 28, 0.14); }
  .card-link :deep(.tile) { transition: box-shadow 0.2s; }
}

/* garderoba demo */
.card-link { position: relative; }
.sample-tag {
  position: absolute;
  top: 8px;
  left: 8px;
  padding: 3px 8px;
  border-radius: 999px;
  background: rgba(27, 45, 30, 0.88);
  color: var(--gold-light);
  font-size: 9.5px;
  font-weight: 700;
  letter-spacing: 1.2px;
  text-transform: uppercase;
}
.sample-banner {
  display: flex;
  flex-direction: column;
  gap: 12px;
  padding: 14px 16px;
  border-radius: 20px;
  border: 1px dashed rgba(27, 45, 30, 0.3);
  background: rgba(229, 201, 155, 0.18);
}
.sample-text { display: flex; flex-direction: column; gap: 3px; }
.sample-title { font-family: var(--serif); font-weight: 600; font-size: 16px; color: var(--ink); }
.sample-sub { font-size: 13px; line-height: 1.4; color: var(--text); }
.sample-actions { display: flex; gap: 10px; }
.sample-actions button { flex: 1; height: 42px; border-radius: 999px; font: inherit; font-weight: 600; font-size: 12px; letter-spacing: 1px; text-transform: uppercase; cursor: pointer; }
.sample-add { border: 0; background: var(--ink); color: #f4eee4; }
.sample-remove { border: 1px solid rgba(27, 45, 30, 0.25); background: transparent; color: var(--ink); }
.empty-sample { background: transparent; border: 1px solid rgba(27, 45, 30, 0.25); color: var(--ink); }
.hint.small { font-size: 12.5px; }
@media (min-width: 821px) {
  .sample-banner { flex-direction: row; align-items: center; }
  .sample-actions { flex-shrink: 0; }
  .sample-actions button { padding: 0 20px; }
}
</style>
