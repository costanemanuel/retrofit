<script setup>
// Log an outfit → POST /api/outfits { title, occasion, wornDate, notes, itemIds }.
// Alegi data, ocazia și piesele purtate din garderoba ta.
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import AppIcon from '@/components/app/AppIcon.vue'
import GarmentTile from '@/components/app/GarmentTile.vue'
import { cachedWardrobe, outfitsApi, wardrobeApi } from '@/api'
import { photoUrl } from '@/lib/photo'
import { CATEGORIES, itemCategory, itemColor, itemDetails, itemIcon, itemName, parseColors } from '@/lib/wardrobe'

const OCCASIONS = [
  'Everyday / Smart Casual',
  'University / Work',
  'Formal / Tailored',
  'Date / Evening',
  'Weekend / Relaxed',
  'Gym / Active'
]

const toIso = (d) => new Date(d.getTime() - d.getTimezoneOffset() * 60000).toISOString().slice(0, 10)

const router = useRouter()
const items = ref(cachedWardrobe() ?? [])
const loading = ref(cachedWardrobe() === null)
const dayOffset = ref(0) // 0 = azi, -1 = ieri…
const occasion = ref(OCCASIONS[0])
const title = ref('')
const notes = ref('')
const selected = ref([])
const category = ref(null)
const query = ref('')
const saving = ref(false)
const error = ref('')

onMounted(() => {
  wardrobeApi
    .list()
    .then((l) => (items.value = l))
    .catch((e) => (error.value = e.message || 'Could not load your wardrobe.'))
    .finally(() => (loading.value = false))
})

const date = computed(() => {
  const d = new Date()
  d.setDate(d.getDate() + dayOffset.value)
  return d
})
const dateLabel = computed(() =>
  dayOffset.value === 0
    ? 'Today'
    : dayOffset.value === -1
      ? 'Yesterday'
      : date.value.toLocaleDateString(undefined, { weekday: 'short', day: 'numeric', month: 'short' })
)

const visible = computed(() => {
  const q = query.value.trim().toLowerCase()
  return items.value
    .filter((i) => !category.value || itemCategory(i) === category.value)
    .filter((i) => !q || `${itemName(i)} ${itemColor(i)} ${itemDetails(i)}`.toLowerCase().includes(q))
})
const owned = computed(() => CATEGORIES.filter((c) => items.value.some((i) => itemCategory(i) === c.value)))

const toggle = (id) => {
  selected.value = selected.value.includes(id) ? selected.value.filter((x) => x !== id) : [...selected.value, id]
}

async function save() {
  error.value = ''
  if (selected.value.length === 0) {
    error.value = 'Pick at least one piece you wore.'
    return
  }
  saving.value = true
  try {
    await outfitsApi.create({
      title: title.value.trim() || `${occasion.value.split(' / ')[0]} look`,
      occasion: occasion.value,
      wornDate: toIso(date.value),
      notes: notes.value.trim(),
      itemIds: selected.value
    })
    router.push('/journal')
  } catch (e) {
    error.value = e.message || 'Could not save the outfit.'
  } finally {
    saving.value = false
  }
}
</script>

<template>
  <div class="screen narrow-pc">
    <section class="section">
      <p class="eyebrow">Worn on</p>
      <div class="date-row">
        <button class="date-btn" type="button" aria-label="Previous day" @click="dayOffset--">
          <AppIcon name="chevron-left" :size="20" />
        </button>
        <div class="date-center">
          <span class="date-label">{{ dateLabel }}</span>
          <span class="date-sub">{{ toIso(date) }}</span>
        </div>
        <button class="date-btn" type="button" aria-label="Next day" :disabled="dayOffset === 0" @click="dayOffset = Math.min(0, dayOffset + 1)">
          <AppIcon name="chevron-right" :size="20" />
        </button>
      </div>
    </section>

    <section class="section">
      <p class="eyebrow">Occasion</p>
      <div class="wrap">
        <button v-for="o in OCCASIONS" :key="o" type="button" :class="['chip', { active: occasion === o }]" @click="occasion = o">{{ o }}</button>
      </div>
    </section>

    <section class="section">
      <p class="eyebrow">Pieces you wore · {{ selected.length }} selected</p>
      <div class="search">
        <AppIcon name="search" :size="17" color="var(--muted)" />
        <input v-model="query" type="search" placeholder="Search your wardrobe" />
      </div>
      <div class="chip-row">
        <button type="button" :class="['chip', { active: !category }]" @click="category = null">All</button>
        <button v-for="c in owned" :key="c.value" type="button" :class="['chip', { active: category === c.value }]" @click="category = category === c.value ? null : c.value">
          <AppIcon :name="c.icon" :size="16" />{{ c.label }}
        </button>
      </div>

      <div v-if="loading" class="spinner"></div>
      <div v-else class="grid">
        <button v-for="i in visible" :key="i.id" type="button" :class="['cell', { on: selected.includes(i.id) }]" @click="toggle(i.id)">
          <span class="ring">
            <GarmentTile :icon="itemIcon(i)" :swatches="parseColors(itemColor(i)).slice(0, 2)" size="sm" :photo="photoUrl(i)" />
            <span v-if="selected.includes(i.id)" class="check"><AppIcon name="check" :size="12" color="var(--gold-light)" /></span>
          </span>
          <span class="cell-name">{{ itemName(i) }}</span>
          <span v-if="itemDetails(i)" class="cell-details">{{ itemDetails(i) }}</span>
        </button>
        <p v-if="!visible.length" class="hint">No pieces match.</p>
      </div>
    </section>

    <label class="field">
      <span class="eyebrow">Title (optional)</span>
      <span class="input-wrap"><input v-model="title" class="input" maxlength="120" :placeholder="`${occasion.split(' / ')[0]} look`" /></span>
    </label>
    <label class="field">
      <span class="eyebrow">Notes (optional)</span>
      <span class="input-wrap"><textarea v-model="notes" class="input" maxlength="2000" placeholder="How it felt, compliments, what you'd change…"></textarea></span>
    </label>

    <div class="stack" style="gap: 12px">
      <p v-if="error" class="error-text">{{ error }}</p>
      <button class="btn btn-primary block" type="button" :disabled="saving" @click="save">
        <span v-if="saving" class="spinner small light"></span>
        <template v-else><AppIcon name="check" :size="18" />Save to journal</template>
      </button>
    </div>
  </div>
</template>

<style scoped>
.section { display: flex; flex-direction: column; gap: 12px; }
.wrap { display: flex; flex-wrap: wrap; gap: 8px; }
.date-row { display: flex; align-items: center; padding: 6px; border-radius: 999px; background: var(--surface); border: 1px solid var(--line); }
.date-btn { width: 44px; height: 44px; border-radius: 50%; border: 0; background: var(--bg); color: var(--ink); display: grid; place-items: center; cursor: pointer; }
.date-btn:disabled { opacity: 0.3; cursor: default; }
.date-center { flex: 1; display: flex; flex-direction: column; align-items: center; }
.date-label { font-family: var(--serif); font-style: italic; font-weight: 600; font-size: 20px; color: var(--ink); }
.date-sub { font-size: 11.5px; color: var(--muted); }
.search { display: flex; align-items: center; gap: 10px; height: 44px; padding: 0 14px; border-radius: 999px; background: var(--surface); border: 1px solid var(--line); }
.search input { flex: 1; min-width: 0; border: 0; outline: 0; background: transparent; font: inherit; font-size: 14.5px; color: var(--text); }
.grid { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 12px; }
.cell { display: flex; flex-direction: column; gap: 5px; border: 0; background: none; padding: 0; cursor: pointer; text-align: center; min-width: 0; }
.ring { position: relative; display: block; padding: 2px; border-radius: 17px; border: 1.5px solid transparent; }
.cell.on .ring { border-color: var(--ink); }
.check { position: absolute; right: -4px; top: -4px; width: 20px; height: 20px; border-radius: 50%; background: var(--ink); display: grid; place-items: center; }
.cell-name { font-size: 10.5px; line-height: 1.25; color: var(--text); display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; }
.cell.on .cell-name { color: var(--ink); font-weight: 600; }
.cell-details { font-weight: 500; font-size: 9.5px; line-height: 1.2; color: var(--gold-deep); margin-top: -2px; }
.cell.on .cell-details { color: var(--ink); }

@media (min-width: 821px) {
  .narrow-pc { max-width: 900px; }
  .grid { grid-template-columns: repeat(auto-fill, minmax(110px, 1fr)); gap: 16px; }
  .cell-name { font-size: 12px; }
  .cell-details { font-size: 10.5px; }
}
</style>
