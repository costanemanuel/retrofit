<script setup>
import { ref, computed } from 'vue'

const props = defineProps({
  outfits: {
    type: Array,
    required: true
  },
  selectedItems: {
    type: Array,
    default: () => []
  },
  palette: {
    type: Array,
    required: true
  },
  saving: {
    type: Boolean,
    default: false
  }
})

const emit = defineEmits(['close', 'save-outfit', 'delete-outfit', 'remove-selected'])

const todayStr = () => new Date().toISOString().slice(0, 10)

const title = ref('')
const occasion = ref('Everyday / Smart Casual')
const wornDate = ref(todayStr())
const notes = ref('')
const formError = ref('')

const occasions = [
  'Everyday / Smart Casual',
  'University / Work',
  'Formal / Tailored',
  'Date / Evening',
  'Weekend / Relaxed',
  'Gym / Active'
]

const itemName = (item) => item.customName || item.effectiveName || 'Garment'
const itemCategory = (item) => item.category || item.effectiveCategory || ''
const itemColor = (item) => item.color || item.effectiveColor || ''

const parseColors = (colorStr) => {
  if (!colorStr) return [{ name: 'Cream', hex: '#F3EAD9' }]
  return colorStr.split('+').map(p => p.trim()).filter(Boolean).map(part => {
    const hexMatch = part.match(/#[0-9A-Fa-f]{6}/)
    const cleanName = part.replace(/\s*\(#[0-9A-Fa-f]{6}\)/, '').trim()
    if (hexMatch) return { name: cleanName || 'Shade', hex: hexMatch[0].toUpperCase() }
    const found = props.palette.find(c => part.toLowerCase().includes(c.name.toLowerCase()))
    return found ? { name: found.name, hex: found.hex } : { name: part, hex: '#8B7D6B' }
  })
}

const formatDate = (dateStr) => {
  if (!dateStr) return ''
  const d = new Date(dateStr + 'T00:00:00')
  return d.toLocaleDateString('en-US', { weekday: 'short', month: 'short', day: 'numeric', year: 'numeric' })
}

// Top 5 cele mai purtate piese din jurnal
const mostWornPieces = computed(() => {
  const counts = new Map()
  for (const log of props.outfits) {
    for (const item of (log.items || [])) {
      if (!counts.has(item.id)) {
        counts.set(item.id, { item, count: 1 })
      } else {
        counts.get(item.id).count++
      }
    }
  }
  return Array.from(counts.values())
    .sort((a, b) => b.count - a.count)
    .slice(0, 5)
})

const submitOutfit = () => {
  if (props.selectedItems.length < 2) {
    formError.value = 'Select at least 2 pieces from your wardrobe first.'
    return
  }
  formError.value = ''
  emit('save-outfit', {
    title: title.value.trim() || `${occasion.value} Look`,
    occasion: occasion.value,
    wornDate: wornDate.value || todayStr(),
    notes: notes.value.trim(),
    itemIds: props.selectedItems.map(i => i.id)
  })
  title.value = ''
  notes.value = ''
}
</script>

<template>
  <div class="journal-backdrop" @click.self="emit('close')">
    <div class="journal-modal" role="dialog" aria-modal="true" aria-labelledby="journal-title">
      <div class="journal-header">
        <div>
          <span class="journal-eyebrow">STYLE CHRONICLE &bull; WEAR HISTORY</span>
          <h2 id="journal-title" class="journal-title">Sartorial Outfit Journal</h2>
        </div>
        <button type="button" class="close-btn" aria-label="Close journal" @click="emit('close')">&times;</button>
      </div>

      <div class="journal-body">
        <!-- Secțiune Log New Outfit (apare când ai piese selectate) -->
        <section v-if="selectedItems.length > 0" class="log-builder-card">
          <div class="builder-head">
            <span class="section-tag">LOG SELECTED ENSEMBLE ({{ selectedItems.length }} PIECES)</span>
          </div>

          <div class="selected-pills">
            <span v-for="item in selectedItems" :key="item.id" class="sel-pill">
              <span
                class="sel-dot"
                :style="{ backgroundColor: parseColors(itemColor(item))[0]?.hex }"
              ></span>
              {{ itemName(item) }}
              <button
                type="button"
                class="sel-remove"
                :aria-label="`Remove ${itemName(item)}`"
                @click="emit('remove-selected', item.id)"
              >
                &times;
              </button>
            </span>
          </div>

          <form class="log-form" @submit.prevent="submitOutfit">
            <div class="log-grid">
              <div class="field">
                <label>Outfit Title (optional)</label>
                <input
                  v-model="title"
                  type="text"
                  placeholder="ex: Navy Pinstripe & Cream Knit..."
                />
              </div>

              <div class="field">
                <label>Occasion</label>
                <select v-model="occasion">
                  <option v-for="occ in occasions" :key="occ" :value="occ">{{ occ }}</option>
                </select>
              </div>

              <div class="field">
                <label>Date Worn</label>
                <input v-model="wornDate" type="date" />
              </div>

              <div class="field">
                <label>Fit / Proportions Note</label>
                <input
                  v-model="notes"
                  type="text"
                  placeholder="ex: Felt sharp, great 1/3 - 2/3 proportions..."
                />
              </div>
            </div>

            <p v-if="formError" class="err-msg">{{ formError }}</p>

            <div class="log-actions">
              <button type="submit" class="save-outfit-btn" :disabled="saving">
                {{ saving ? 'LOGGING...' : 'SAVE TO JOURNAL' }}
              </button>
            </div>
          </form>
        </section>

        <!-- Statistici rapide rotație -->
        <section v-if="mostWornPieces.length > 0" class="rotation-strip">
          <span class="section-tag">MOST WORN STAPLES</span>
          <div class="staples-row">
            <div v-for="entry in mostWornPieces" :key="entry.item.id" class="staple-badge">
              <span
                class="sel-dot"
                :style="{ backgroundColor: parseColors(itemColor(entry.item))[0]?.hex }"
              ></span>
              <span class="staple-name">{{ itemName(entry.item) }}</span>
              <span class="staple-count">{{ entry.count }}&times;</span>
            </div>
          </div>
        </section>

        <!-- Istoricul cronologic -->
        <section class="history-section">
          <div class="history-head">
            <span class="section-tag">LOGGED OUTFITS ({{ outfits.length }})</span>
            <span v-if="selectedItems.length === 0" class="hint-text">
              Tip: Select 2+ garments on your wardrobe cards to log a new look.
            </span>
          </div>

          <div v-if="outfits.length === 0" class="empty-journal">
            <p>No outfits logged yet. Select pieces from your closet and record what you wore today.</p>
          </div>

          <div v-else class="timeline-list">
            <article v-for="log in outfits" :key="log.id" class="timeline-card">
              <div class="tl-top">
                <div class="tl-meta">
                  <span class="tl-date">{{ formatDate(log.wornDate) }}</span>
                  <span class="tl-occasion">{{ log.occasion }}</span>
                </div>
                <button
                  type="button"
                  class="tl-delete"
                  title="Delete entry"
                  @click="emit('delete-outfit', log.id)"
                >
                  REMOVE
                </button>
              </div>

              <h3 class="tl-title">{{ log.title }}</h3>

              <div class="tl-items">
                <span v-for="piece in log.items" :key="piece.id" class="tl-piece-chip">
                  <span
                    class="sel-dot"
                    :style="{ backgroundColor: parseColors(itemColor(piece))[0]?.hex }"
                  ></span>
                  <span class="tl-piece-cat">{{ itemCategory(piece) }}:</span>
                  <strong>{{ itemName(piece) }}</strong>
                </span>
              </div>

              <p v-if="log.notes" class="tl-notes">“{{ log.notes }}”</p>
            </article>
          </div>
        </section>
      </div>
    </div>
  </div>
</template>

<style scoped>
.journal-backdrop {
  position: fixed;
  inset: 0;
  background-color: rgba(27, 45, 30, 0.62);
  backdrop-filter: blur(6px);
  z-index: 1100;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 1.2rem;
}

.journal-modal {
  background-color: #f3ead9;
  border: 1px solid #5b4d36;
  border-radius: 14px;
  width: 100%;
  max-width: 56rem;
  max-height: 90vh;
  overflow-y: auto;
  padding: 2rem 2.2rem;
  color: #1B2D1E;
  box-shadow: 0 30px 60px -15px rgba(0, 0, 0, 0.45);
  box-sizing: border-box;
}

.journal-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  padding-bottom: 1rem;
  margin-bottom: 1.5rem;
  border-bottom: 1px solid rgba(69, 58, 38, 0.16);
}

.journal-eyebrow {
  font-family: var(--font-sans);
  font-size: 0.65rem;
  letter-spacing: 0.22em;
  color: #5b4d36;
}

.journal-title {
  font-family: var(--font-serif);
  font-size: 1.85rem;
  font-style: italic;
  font-weight: 400;
  margin: 0.3rem 0 0;
}

.close-btn {
  background: none;
  border: none;
  font-size: 1.8rem;
  line-height: 1;
  color: #5b4d36;
  cursor: pointer;
}

.journal-body {
  display: flex;
  flex-direction: column;
  gap: 1.6rem;
}

.section-tag {
  font-family: var(--font-sans);
  font-size: 0.68rem;
  font-weight: 700;
  letter-spacing: 0.18em;
  color: #5b4d36;
}

/* Builder */
.log-builder-card {
  background-color: #e7dac5;
  border: 1.5px solid #1B2D1E;
  border-radius: 12px;
  padding: 1.3rem 1.4rem;
}

.selected-pills {
  display: flex;
  flex-wrap: wrap;
  gap: 0.5rem;
  margin: 0.75rem 0 1.1rem;
}

.sel-pill {
  display: inline-flex;
  align-items: center;
  gap: 0.45rem;
  background-color: #f3ead9;
  border: 1px solid rgba(69, 58, 38, 0.25);
  border-radius: 999px;
  padding: 0.3rem 0.7rem;
  font-family: var(--font-sans);
  font-size: 0.78rem;
  font-weight: 500;
}

.sel-dot {
  width: 11px;
  height: 11px;
  border-radius: 50%;
  border: 1px solid rgba(0, 0, 0, 0.25);
  flex-shrink: 0;
}

.sel-remove {
  background: none;
  border: none;
  color: #7a2828;
  font-size: 1rem;
  line-height: 1;
  cursor: pointer;
  padding: 0 0.1rem;
}

.log-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 0.85rem;
}

.field {
  display: flex;
  flex-direction: column;
  gap: 0.3rem;
}

.field label {
  font-family: var(--font-sans);
  font-size: 0.64rem;
  font-weight: 600;
  letter-spacing: 0.12em;
  text-transform: uppercase;
  color: #5b4d36;
}

.field input,
.field select {
  background-color: #f3ead9;
  border: 1px solid rgba(69, 58, 38, 0.2);
  border-radius: 6px;
  padding: 0.6rem 0.8rem;
  font-family: var(--font-sans);
  font-size: 0.86rem;
  color: #1B2D1E;
}

.err-msg {
  color: #7a2828;
  font-size: 0.8rem;
  margin: 0.6rem 0 0;
}

.log-actions {
  display: flex;
  justify-content: flex-end;
  margin-top: 1rem;
}

.save-outfit-btn {
  background-color: #1B2D1E;
  color: #f3ead9;
  border: none;
  border-radius: 6px;
  padding: 0.75rem 1.5rem;
  font-family: var(--font-sans);
  font-size: 0.72rem;
  letter-spacing: 0.16em;
  cursor: pointer;
}

/* Rotation strip */
.rotation-strip {
  background-color: rgba(231, 218, 197, 0.65);
  border: 1px solid rgba(69, 58, 38, 0.16);
  border-radius: 10px;
  padding: 0.9rem 1.1rem;
}

.staples-row {
  display: flex;
  flex-wrap: wrap;
  gap: 0.55rem;
  margin-top: 0.6rem;
}

.staple-badge {
  display: inline-flex;
  align-items: center;
  gap: 0.45rem;
  background-color: #f3ead9;
  border: 1px solid rgba(69, 58, 38, 0.18);
  border-radius: 6px;
  padding: 0.3rem 0.65rem;
  font-family: var(--font-sans);
  font-size: 0.76rem;
}

.staple-count {
  font-weight: 700;
  color: #5b4d36;
}

/* History */
.history-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  flex-wrap: wrap;
  gap: 0.5rem;
  margin-bottom: 0.9rem;
}

.hint-text {
  font-family: var(--font-sans);
  font-size: 0.75rem;
  font-style: italic;
  color: #5b4d36;
}

.empty-journal {
  text-align: center;
  padding: 2.5rem 1rem;
  border: 1px dashed rgba(69, 58, 38, 0.25);
  border-radius: 10px;
  font-family: var(--font-sans);
  font-size: 0.88rem;
  color: #5b4d36;
}

.timeline-list {
  display: flex;
  flex-direction: column;
  gap: 1rem;
}

.timeline-card {
  background-color: #e7dac5;
  border: 1px solid rgba(69, 58, 38, 0.18);
  border-radius: 10px;
  padding: 1.15rem 1.3rem;
}

.tl-top {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 0.45rem;
}

.tl-meta {
  display: flex;
  align-items: center;
  gap: 0.7rem;
}

.tl-date {
  font-family: var(--font-sans);
  font-size: 0.72rem;
  font-weight: 700;
  letter-spacing: 0.08em;
  text-transform: uppercase;
  color: #1B2D1E;
}

.tl-occasion {
  font-family: var(--font-sans);
  font-size: 0.68rem;
  background-color: #f3ead9;
  padding: 0.2rem 0.55rem;
  border-radius: 4px;
  color: #5b4d36;
}

.tl-delete {
  background: none;
  border: none;
  font-family: var(--font-sans);
  font-size: 0.64rem;
  letter-spacing: 0.14em;
  color: #7a2828;
  cursor: pointer;
}

.tl-title {
  font-family: var(--font-serif);
  font-size: 1.25rem;
  margin: 0 0 0.75rem;
}

.tl-items {
  display: flex;
  flex-wrap: wrap;
  gap: 0.45rem;
}

.tl-piece-chip {
  display: inline-flex;
  align-items: center;
  gap: 0.4rem;
  background-color: #f3ead9;
  border-radius: 6px;
  padding: 0.3rem 0.65rem;
  font-family: var(--font-sans);
  font-size: 0.76rem;
}

.tl-piece-cat {
  color: #5b4d36;
  font-size: 0.7rem;
}

.tl-notes {
  font-family: var(--font-serif);
  font-style: italic;
  font-size: 0.88rem;
  color: #5b4d36;
  margin: 0.75rem 0 0;
}

@media (max-width: 768px) {
  .log-grid {
    grid-template-columns: 1fr;
  }
}
</style>
