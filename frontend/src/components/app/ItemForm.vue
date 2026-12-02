<script setup>
// Formularul unei piese, folosit la "New piece" și "Edit piece" (ca ItemForm din aplicație).
// Pătratul de sus e o previzualizare live: se schimbă când alegi categoria, tipul și culorile.
// Dacă ecranul trimite onChoosePhoto, sub el apare butonul pentru poza reală.
// La Save emite exact JSON-ul pe care îl așteaptă backend-ul.
import { computed, ref } from 'vue'
import AppIcon from './AppIcon.vue'
import GarmentTile from './GarmentTile.vue'
import {
  CATEGORIES, FABRICS, PALETTE, PATTERNS, SEASONS, fitOptionsFor, formatColors, formatSeasons, garmentIcon,
  parseColors, parseSeasons, parsePrice } from '@/lib/wardrobe'

const props = defineProps({
  initial: { type: Object, required: true },
  submitLabel: { type: String, required: true },
  onSubmit: { type: Function, required: true },
  photo: { type: String, default: null },
  photoBusy: { type: Boolean, default: false },
  canPhoto: { type: Boolean, default: false }
})
const emit = defineEmits(['choose-photo', 'remove-photo'])

const MAX_COLORS = 3
const form = ref({ ...props.initial })
const selectedColors = ref(parseColors(props.initial.color))
const seasons = ref(parseSeasons(props.initial.season))
const saving = ref(false)
const error = ref('')

const fit = computed(() => fitOptionsFor(form.value.category))
const caption = computed(() =>
  [form.value.fabric, form.value.pattern !== 'Solid' ? form.value.pattern : null, form.value.fit].filter(Boolean).join(' · ')
)

// Pantofii și accesoriile au propria listă de stiluri și pornesc cu piele
function changeCategory(category) {
  const next = fitOptionsFor(category)
  const f = form.value
  const special = category === 'Footwear' || category === 'Accessories'
  const wasSpecial = f.category === 'Footwear' || f.category === 'Accessories'
  form.value = {
    ...f,
    category,
    fit: next.options.includes(f.fit) ? f.fit : special ? next.options[0] : 'Regular Fit',
    fabric: special && !wasSpecial ? 'Leather' : f.fabric
  }
}

function toggleColor(swatch) {
  const current = selectedColors.value
  if (current.some((c) => c.hex === swatch.hex)) selectedColors.value = current.filter((c) => c.hex !== swatch.hex)
  else if (current.length >= MAX_COLORS) selectedColors.value = [...current.slice(1), swatch]
  else selectedColors.value = [...current, swatch]
}

function toggleSeason(s) {
  seasons.value = seasons.value.includes(s) ? seasons.value.filter((x) => x !== s) : [...seasons.value, s]
}

const colorIndex = (p) => selectedColors.value.findIndex((c) => c.hex === p.hex)

async function submit() {
  error.value = ''
  if (!form.value.customName.trim()) {
    error.value = 'Give the piece a name, e.g. “Navy chalk-stripe suit”.'
    return
  }
  if (selectedColors.value.length === 0) {
    error.value = 'Pick at least one color.'
    return
  }
  saving.value = true
  try {
    await props.onSubmit({
      ...form.value,
      customName: form.value.customName.trim(),
      notes: (form.value.notes || '').trim(),
      price: parsePrice(form.value.price),
      color: formatColors(selectedColors.value),
      season: formatSeasons(seasons.value)
    })
  } catch (e) {
    error.value = e.message || 'Could not save the piece.'
  } finally {
    saving.value = false
  }
}
</script>

<template>
  <div class="item-form">
    <aside class="preview">
      <GarmentTile size="lg" :icon="garmentIcon(form.category, form.fit, form.customName)" :swatches="selectedColors" :photo="photo" />
      <div v-if="canPhoto" class="photo-row">
        <button class="btn btn-secondary" type="button" :disabled="photoBusy" style="flex: 1" @click="emit('choose-photo')">
          <span v-if="photoBusy" class="spinner small"></span>
          <template v-else><AppIcon name="camera" :size="18" />{{ photo ? 'Change photo' : 'Add a real photo' }}</template>
        </button>
        <button v-if="photo && !photoBusy" class="btn btn-danger" type="button" @click="emit('remove-photo')">
          <AppIcon name="trash" :size="18" />Remove
        </button>
      </div>
      <p class="caption">{{ caption }}</p>
      <slot name="preview-extra" />
    </aside>

    <form class="fields" @submit.prevent="submit">
      <label class="field">
        <span class="eyebrow">Name</span>
        <span class="input-wrap"><input v-model="form.customName" class="input" maxlength="100" placeholder="e.g. Camel overcoat" /></span>
      </label>

      <section class="section">
        <p class="eyebrow">Category</p>
        <div class="wrap">
          <button v-for="c in CATEGORIES" :key="c.value" type="button" :class="['chip', { active: form.category === c.value }]" @click="changeCategory(c.value)">
            <AppIcon :name="c.icon" :size="16" />{{ c.label }}
          </button>
        </div>
      </section>

      <section class="section">
        <p class="eyebrow">{{ fit.label }}</p>
        <div class="wrap">
          <button v-for="o in fit.options" :key="o" type="button" :class="['chip', { active: form.fit === o }]" @click="form.fit = o">{{ o }}</button>
        </div>
      </section>

      <section class="section">
        <p class="eyebrow">Colors · {{ selectedColors.length }}/{{ MAX_COLORS }}</p>
        <div class="palette">
          <button
            v-for="p in PALETTE"
            :key="p.hex"
            type="button"
            :title="p.name"
            :aria-label="p.name"
            :class="['ring', { active: colorIndex(p) >= 0 }]"
            @click="toggleColor(p)"
          >
            <span class="dot" :style="{ backgroundColor: p.hex, color: p.hex === '#FAFAFA' || p.hex === '#F3EAD9' ? 'var(--ink)' : '#fff' }">
              {{ colorIndex(p) >= 0 ? colorIndex(p) + 1 : '' }}
            </span>
          </button>
        </div>
        <p class="hint">{{ selectedColors.length ? selectedColors.map((c) => c.name).join('  +  ') : 'Tap up to three colors, main color first.' }}</p>
      </section>

      <section class="section">
        <p class="eyebrow">Fabric</p>
        <div class="wrap">
          <button v-for="f in FABRICS" :key="f" type="button" :class="['chip', { active: form.fabric === f }]" @click="form.fabric = f">{{ f }}</button>
        </div>
      </section>

      <section class="section">
        <p class="eyebrow">Pattern</p>
        <div class="wrap">
          <button v-for="p in PATTERNS" :key="p" type="button" :class="['chip', { active: form.pattern === p }]" @click="form.pattern = p">{{ p }}</button>
        </div>
      </section>

      <section class="section">
        <p class="eyebrow">Season</p>
        <div class="wrap">
          <button type="button" :class="['chip', { active: seasons.length === 0 }]" @click="seasons = []">All-Season</button>
          <button v-for="s in SEASONS" :key="s" type="button" :class="['chip', { active: seasons.includes(s) }]" @click="toggleSeason(s)">{{ s }}</button>
        </div>
      </section>

      <label class="field">
        <span class="eyebrow">Price (optional, lei)</span>
        <span class="input-wrap">
          <input v-model="form.price" class="input" inputmode="decimal" placeholder="e.g. 349 — for real cost per wear" />
        </span>
      </label>

      <label class="field">
        <span class="eyebrow">Notes</span>
        <span class="input-wrap">
          <textarea v-model="form.notes" class="input" maxlength="500" placeholder="Brand, tailor, how it fits, what it pairs with…"></textarea>
        </span>
      </label>

      <div class="stack" style="gap: 12px">
        <p v-if="error" class="error-text">{{ error }}</p>
        <button class="btn btn-primary block" type="submit" :disabled="saving">
          <span v-if="saving" class="spinner small light"></span>
          <template v-else><AppIcon name="check" :size="18" />{{ submitLabel }}</template>
        </button>
        <slot name="footer" />
      </div>
    </form>
  </div>
</template>

<style scoped>
.item-form { display: flex; flex-direction: column; gap: 28px; }
.preview { display: flex; flex-direction: column; gap: 12px; }
.photo-row { display: flex; gap: 10px; }
.caption { margin: 0; font-size: 13px; color: var(--muted); text-align: center; }
.fields { display: flex; flex-direction: column; gap: 28px; }
.section { display: flex; flex-direction: column; gap: 12px; }
.wrap { display: flex; flex-wrap: wrap; gap: 8px; }
.palette { display: flex; flex-wrap: wrap; gap: 8px; }
.ring { padding: 3px; border-radius: 24px; border: 1.5px solid transparent; background: none; cursor: pointer; }
.ring.active { border-color: var(--ink); }
.dot {
  width: 34px;
  height: 34px;
  border-radius: 50%;
  border: 1px solid rgba(0, 0, 0, 0.12);
  display: grid;
  place-items: center;
  font-weight: 600;
  font-size: 12px;
}

@media (min-width: 821px) {
  .item-form { display: grid; grid-template-columns: minmax(300px, 420px) 1fr; gap: 44px; align-items: start; }
  .preview { position: sticky; top: calc(var(--topbar-h) + 80px); }
}
</style>
