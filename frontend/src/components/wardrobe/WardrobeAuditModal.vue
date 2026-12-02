<script setup>
import { ref, computed } from 'vue'

const props = defineProps({
  items: {
    type: Array,
    required: true
  },
  palette: {
    type: Array,
    required: true
  }
})

const emit = defineEmits(['close', 'add-suggested'])

const normalized = (val) => (val ?? '').toString().trim().toLowerCase()

const itemName = (item) => item.customName || item.effectiveName || ''
const itemCategory = (item) => item.category || item.effectiveCategory || ''
const itemColor = (item) => item.color || item.effectiveColor || ''
const itemFabric = (item) => item.fabric || item.effectiveFabric || 'Wool'
const itemSeason = (item) => item.season || 'All-Season'

const seasons = ['Spring', 'Summer', 'Autumn', 'Winter']

const neutralAnchors = [
  'cream', 'ivory white', 'sand beige', 'camel', 'taupe',
  'espresso brown', 'chocolate brown', 'olive', 'sage green',
  'forest green', 'navy', 'slate blue', 'charcoal', 'heather grey', 'black'
]

const parseColors = (colorStr) => {
  if (!colorStr) return [{ name: 'Cream', hex: '#F3EAD9' }]
  return colorStr.split('+').map(p => p.trim()).filter(Boolean).map(part => {
    const hexMatch = part.match(/#[0-9A-Fa-f]{6}/)
    const cleanName = part.replace(/\s*\(#[0-9A-Fa-f]{6}\)/, '').trim()
    if (hexMatch) {
      return { name: cleanName || 'Shade', hex: hexMatch[0].toUpperCase() }
    }
    const found = props.palette.find(c => part.toLowerCase().includes(c.name.toLowerCase()))
    return found ? { name: found.name, hex: found.hex } : { name: part, hex: '#8B7D6B' }
  })
}

const itemSeasons = (item) => {
  const s = itemSeason(item)
  if (s === 'All-Season') return [...seasons]
  return s.split(',').map(x => x.trim()).filter(Boolean)
}

// ---------------------------------------------------------------------------
// 1. STATISTICI PE CATEGORII & SEZOANE
// ---------------------------------------------------------------------------
const categoryStats = computed(() => {
  const cats = ['Tops', 'Bottoms', 'Tailoring', 'Outerwear', 'Footwear', 'Accessories', 'Activewear']
  const total = props.items.length || 1
  return cats.map(cat => {
    const count = props.items.filter(i => normalized(itemCategory(i)) === normalized(cat)).length
    return {
      name: cat,
      count,
      pct: Math.round((count / total) * 100)
    }
  })
})

const seasonStats = computed(() => {
  return seasons.map(season => {
    const matching = props.items.filter(i => itemSeasons(i).includes(season))
    const tops = matching.filter(i => normalized(itemCategory(i)) === 'tops').length
    const bottoms = matching.filter(i => normalized(itemCategory(i)) === 'bottoms').length
    const footwear = matching.filter(i => normalized(itemCategory(i)) === 'footwear').length
    const layering = matching.filter(i => ['tailoring', 'outerwear'].includes(normalized(itemCategory(i)))).length

    return {
      season,
      total: matching.length,
      tops,
      bottoms,
      footwear,
      layering
    }
  })
})

// ---------------------------------------------------------------------------
// 2. ANALIZA CROMATICĂ (EARTH PALETTE VS ACCENTS)
// ---------------------------------------------------------------------------
const colorDistribution = computed(() => {
  const map = new Map()
  let neutralCount = 0
  let accentCount = 0

  for (const item of props.items) {
    const cols = parseColors(itemColor(item))
    const primary = cols[0]
    if (!primary) continue

    const isNeutral = neutralAnchors.includes(normalized(primary.name))
    if (isNeutral) neutralCount++
    else accentCount++

    if (!map.has(primary.name)) {
      map.set(primary.name, { name: primary.name, hex: primary.hex, count: 1, isNeutral })
    } else {
      map.get(primary.name).count++
    }
  }

  const total = props.items.length || 1
  const list = Array.from(map.values()).sort((a, b) => b.count - a.count)

  return {
    list: list.slice(0, 8),
    neutralPct: Math.round((neutralCount / total) * 100),
    accentPct: Math.round((accentCount / total) * 100)
  }
})

// ---------------------------------------------------------------------------
// 3. DETECTARE CAPSULE GAPS (GOLURI ÎN GARDEROBĂ)
// ---------------------------------------------------------------------------
const capsuleGaps = computed(() => {
  const gaps = []
  const items = props.items

  if (items.length === 0) {
    return [{
      severity: 'high',
      title: 'Empty Archive',
      desc: 'Start by adding 3 neutral tops, 2 pairs of tailored or relaxed trousers, and 1 pair of leather shoes.',
      suggestedCategory: 'Bottoms'
    }]
  }

  const topsCount = items.filter(i => normalized(itemCategory(i)) === 'tops').length
  const bottomsCount = items.filter(i => normalized(itemCategory(i)) === 'bottoms').length
  const tailoringCount = items.filter(i => normalized(itemCategory(i)) === 'tailoring').length
  const outerwearCount = items.filter(i => normalized(itemCategory(i)) === 'outerwear').length
  const footwearCount = items.filter(i => normalized(itemCategory(i)) === 'footwear').length
  const accessoriesCount = items.filter(i => normalized(itemCategory(i)) === 'accessories').length

  // Raport Tops / Bottoms
  if (bottomsCount === 0 || topsCount / bottomsCount > 3.2) {
    gaps.push({
      severity: 'high',
      title: 'Bottoms Bottleneck',
      desc: `You have ${topsCount} tops but only ${bottomsCount} bottoms. Adding pleated trousers in Navy, Charcoal, or Sand Beige will multiply your outfit combinations immediately.`,
      suggestedCategory: 'Bottoms'
    })
  }

  // Tailoring
  if (tailoringCount < 2) {
    gaps.push({
      severity: 'medium',
      title: 'Light Tailoring Structure',
      desc: `Only ${tailoringCount} tailoring piece(s) archived. An unstructured Navy or Espresso blazer elevates simple knitwear and tees effortlessly.`,
      suggestedCategory: 'Tailoring'
    })
  }

  // Footwear pe sezoane
  for (const st of seasonStats.value) {
    if (st.footwear === 0) {
      gaps.push({
        severity: 'high',
        title: `No ${st.season} Footwear`,
        desc: `You don't have any shoes tagged for ${st.season}. Consider adding Suede Loafers or Minimalist Leather Sneakers for year-round rotation.`,
        suggestedCategory: 'Footwear'
      })
    }
  }

  // Outerwear pentru tranziție (Spring / Autumn)
  const transitionOuterwear = items.filter(i =>
    normalized(itemCategory(i)) === 'outerwear' &&
    (itemSeasons(i).includes('Spring') || itemSeasons(i).includes('Autumn'))
  ).length

  if (transitionOuterwear === 0 && outerwearCount < 2) {
    gaps.push({
      severity: 'medium',
      title: 'Missing Transitional Outerwear',
      desc: 'For Spring and Autumn layering, a suede blouson, trench coat, or lightweight overshirt bridges the gap between knitwear and winter coats.',
      suggestedCategory: 'Outerwear'
    })
  }

  // Echilibru cromatic
  if (colorDistribution.value.neutralPct < 65) {
    gaps.push({
      severity: 'low',
      title: 'High Accent-to-Neutral Ratio',
      desc: `Only ${colorDistribution.value.neutralPct}% of your pieces use neutral anchor shades. Aim for ~75% neutrals (Cream, Navy, Camel, Charcoal) so pieces mix effortlessly.`,
      suggestedCategory: 'Tops'
    })
  }

  // Accesorii
  if (accessoriesCount < 2) {
    gaps.push({
      severity: 'low',
      title: 'Minimal Finishing Details',
      desc: 'Add a classic leather belt matching your footwear tones and a dress or vintage watch to complete Rule IX.',
      suggestedCategory: 'Accessories'
    })
  }

  return gaps
})

// Scor general 0 - 100
const wardrobeScore = computed(() => {
  if (props.items.length === 0) return 0
  let score = 100
  for (const g of capsuleGaps.value) {
    if (g.severity === 'high') score -= 18
    else if (g.severity === 'medium') score -= 11
    else score -= 6
  }
  return Math.max(25, Math.min(100, score))
})

// ---------------------------------------------------------------------------
// 4. SIMULATOR "WHAT-IF" (TESTEAZĂ O PIESĂ NOUĂ ÎNAINTE SĂ O CUMPERI)
// ---------------------------------------------------------------------------
const simCategory = ref('Tailoring')
const simColor = ref('Navy')
const simSeason = ref('All-Season')

const compatibleMatches = computed(() => {
  const targetCat = normalized(simCategory.value)
  const targetColor = normalized(simColor.value)

  // Ce categorii se combină logic cu piesa simulată
  const complementaryCats = {
    tops: ['bottoms', 'tailoring', 'outerwear', 'footwear', 'accessories'],
    bottoms: ['tops', 'tailoring', 'outerwear', 'footwear', 'accessories'],
    tailoring: ['tops', 'bottoms', 'footwear', 'accessories'],
    outerwear: ['tops', 'bottoms', 'footwear', 'accessories'],
    footwear: ['tops', 'bottoms', 'tailoring', 'outerwear'],
    accessories: ['tops', 'bottoms', 'tailoring', 'outerwear', 'footwear'],
    activewear: ['tops', 'bottoms', 'footwear']
  }

  const allowedCats = complementaryCats[targetCat] || []
  const targetSeasons = simSeason.value === 'All-Season' ? seasons : [simSeason.value]

  return props.items.filter(item => {
    const cat = normalized(itemCategory(item))
    if (!allowedCats.includes(cat)) return false

    // Compatibilitate de sezon
    const iSeasons = itemSeasons(item)
    const hasSeasonOverlap = targetSeasons.some(s => iSeasons.includes(s))
    if (!hasSeasonOverlap) return false

    // Evităm coliziunea exactă de aceeași culoare non-neutră între top și bottom
    const iPrimary = normalized(parseColors(itemColor(item))[0]?.name)
    if (iPrimary === targetColor && !['navy', 'black', 'cream', 'ivory white', 'charcoal'].includes(targetColor)) {
      return false
    }

    return true
  })
})

const simPreviewItems = computed(() => compatibleMatches.value.slice(0, 5))
</script>

<template>
  <div class="audit-backdrop" @click.self="emit('close')">
    <div class="audit-modal" role="dialog" aria-modal="true" aria-labelledby="audit-title">
      <!-- Header -->
      <div class="audit-header">
        <div>
          <span class="audit-eyebrow">SARTORIAL DIAGNOSTICS &bull; CAPSULE ANALYSIS</span>
          <h2 id="audit-title" class="audit-title">Wardrobe Audit &amp; Capsule Gaps</h2>
        </div>
        <button type="button" class="close-btn" aria-label="Close audit" @click="emit('close')">
          &times;
        </button>
      </div>

      <div class="audit-body">
        <!-- 1. Scor & Rezumat -->
        <div class="score-banner">
          <div class="score-circle">
            <span class="score-num">{{ wardrobeScore }}</span>
            <span class="score-label">SCORE</span>
          </div>
          <div class="score-copy">
            <h3>
              {{ wardrobeScore >= 85 ? 'Well-Balanced Capsule Archive' : wardrobeScore >= 65 ? 'Solid Foundation with Minor Gaps' : 'Developing Wardrobe' }}
            </h3>
            <p>
              Analyzing <strong>{{ items.length }}</strong> archived garments across seasonality, neutral-to-accent palette balance
              (<strong>{{ colorDistribution.neutralPct }}%</strong> neutrals / <strong>{{ colorDistribution.accentPct }}%</strong> accents), and layering versatility.
            </p>
          </div>
        </div>

        <!-- 2. Capsule Gaps -->
        <section class="audit-section">
          <h3 class="section-heading">DETECTED CAPSULE GAPS ({{ capsuleGaps.length }})</h3>
          <div v-if="capsuleGaps.length === 0" class="all-good-box">
            No critical gaps detected. Every season and core category is covered.
          </div>
          <div v-else class="gaps-grid">
            <div v-for="(gap, idx) in capsuleGaps" :key="idx" :class="['gap-card', `sev-${gap.severity}`]">
              <div class="gap-top">
                <span class="gap-badge">{{ gap.severity === 'high' ? 'PRIORITY GAP' : gap.severity === 'medium' ? 'RECOMMENDED' : 'REFINEMENT' }}</span>
                <span class="gap-cat">{{ gap.suggestedCategory }}</span>
              </div>
              <h4 class="gap-title">{{ gap.title }}</h4>
              <p class="gap-desc">{{ gap.desc }}</p>
              <button
                type="button"
                class="gap-action-btn"
                @click="emit('add-suggested', gap.suggestedCategory)"
              >
                + ADD {{ gap.suggestedCategory.toUpperCase() }}
              </button>
            </div>
          </div>
        </section>

        <!-- 3. Matrice Sezoane & Paletă -->
        <div class="two-col-grid">
          <section class="audit-section">
            <h3 class="section-heading">SEASONAL COVERAGE</h3>
            <div class="season-table">
              <div v-for="st in seasonStats" :key="st.season" class="season-row">
                <span class="st-name">{{ st.season }}</span>
                <div class="st-bars">
                  <span class="st-pill" :class="{ warn: st.tops === 0 }">Tops: {{ st.tops }}</span>
                  <span class="st-pill" :class="{ warn: st.bottoms === 0 }">Bottoms: {{ st.bottoms }}</span>
                  <span class="st-pill" :class="{ warn: st.footwear === 0 }">Shoes: {{ st.footwear }}</span>
                  <span class="st-pill">Layers: {{ st.layering }}</span>
                </div>
              </div>
            </div>
          </section>

          <section class="audit-section">
            <h3 class="section-heading">DOMINANT PALETTE</h3>
            <div class="palette-bars">
              <div v-for="col in colorDistribution.list" :key="col.name" class="pal-row">
                <span class="pal-swatch" :style="{ backgroundColor: col.hex }"></span>
                <span class="pal-name">{{ col.name }}</span>
                <div class="pal-track">
                  <div
                    class="pal-fill"
                    :style="{ width: `${Math.min(100, Math.round((col.count / (items.length || 1)) * 100 * 2.5))}%`, backgroundColor: col.hex }"
                  ></div>
                </div>
                <span class="pal-count">{{ col.count }}</span>
              </div>
            </div>
          </section>
        </div>

        <!-- 4. Simulator What-If -->
        <section class="audit-section simulator-box">
          <div class="sim-header">
            <h3 class="section-heading">WHAT-IF ACQUISITION SIMULATOR</h3>
            <p class="sim-sub">Test how a new garment integrates with your current wardrobe before buying it.</p>
          </div>

          <div class="sim-controls">
            <div class="sim-field">
              <label>Category</label>
              <select v-model="simCategory">
                <option value="Tailoring">Tailoring (Blazer / Suit)</option>
                <option value="Outerwear">Outerwear (Coat / Jacket)</option>
                <option value="Tops">Tops (Shirt / Knit / Polo)</option>
                <option value="Bottoms">Bottoms (Trousers / Denim)</option>
                <option value="Footwear">Footwear (Loafers / Boots)</option>
                <option value="Accessories">Accessories (Watch / Belt)</option>
              </select>
            </div>

            <div class="sim-field">
              <label>Primary Color</label>
              <select v-model="simColor">
                <option v-for="c in palette" :key="c.name" :value="c.name">{{ c.name }}</option>
              </select>
            </div>

            <div class="sim-field">
              <label>Season</label>
              <select v-model="simSeason">
                <option value="All-Season">All-Season</option>
                <option value="Spring">Spring</option>
                <option value="Summer">Summer</option>
                <option value="Autumn">Autumn</option>
                <option value="Winter">Winter</option>
              </select>
            </div>
          </div>

          <div class="sim-result">
            <div class="sim-metric">
              <span class="sim-big-num">{{ compatibleMatches.length }}</span>
              <span class="sim-metric-text">
                compatible pieces in your closet can pair with a <strong>{{ simColor }} {{ simCategory }}</strong>
              </span>
            </div>

            <div v-if="simPreviewItems.length > 0" class="sim-chips">
              <span v-for="m in simPreviewItems" :key="m.id" class="sim-chip">
                {{ itemName(m) }}
              </span>
              <span v-if="compatibleMatches.length > 5" class="sim-chip more">
                +{{ compatibleMatches.length - 5 }} more
              </span>
            </div>
          </div>
        </section>
      </div>
    </div>
  </div>
</template>

<style scoped>
.audit-backdrop {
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

.audit-modal {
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

.audit-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  padding-bottom: 1rem;
  margin-bottom: 1.5rem;
  border-bottom: 1px solid rgba(69, 58, 38, 0.16);
}

.audit-eyebrow {
  font-family: var(--font-sans);
  font-size: 0.65rem;
  letter-spacing: 0.22em;
  color: #5b4d36;
}

.audit-title {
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
  padding: 0 0.3rem;
}
.close-btn:hover { color: #1B2D1E; }

.audit-body {
  display: flex;
  flex-direction: column;
  gap: 1.8rem;
}

/* Score Banner */
.score-banner {
  display: flex;
  align-items: center;
  gap: 1.5rem;
  background-color: #e7dac5;
  border: 1px solid rgba(69, 58, 38, 0.18);
  border-radius: 12px;
  padding: 1.3rem 1.5rem;
}

.score-circle {
  width: 74px;
  height: 74px;
  border-radius: 50%;
  background-color: #1B2D1E;
  color: #f3ead9;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.score-num {
  font-family: var(--font-serif);
  font-size: 1.65rem;
  line-height: 1;
}

.score-label {
  font-family: var(--font-sans);
  font-size: 0.55rem;
  letter-spacing: 0.16em;
  opacity: 0.8;
  margin-top: 0.2rem;
}

.score-copy h3 {
  font-family: var(--font-serif);
  font-size: 1.25rem;
  margin: 0 0 0.35rem;
}

.score-copy p {
  font-family: var(--font-sans);
  font-size: 0.86rem;
  line-height: 1.55;
  color: #5b4d36;
  margin: 0;
}

.section-heading {
  font-family: var(--font-sans);
  font-size: 0.7rem;
  font-weight: 700;
  letter-spacing: 0.18em;
  color: #5b4d36;
  margin: 0 0 0.85rem;
}

/* Gaps */
.gaps-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(240px, 1fr));
  gap: 1rem;
}

.gap-card {
  background-color: #e7dac5;
  border: 1px solid rgba(69, 58, 38, 0.2);
  border-radius: 10px;
  padding: 1.1rem;
  display: flex;
  flex-direction: column;
}

.gap-card.sev-high { border-left: 3px solid #7a2828; }
.gap-card.sev-medium { border-left: 3px solid #c49133; }
.gap-card.sev-low { border-left: 3px solid #4A5D23; }

.gap-top {
  display: flex;
  justify-content: space-between;
  font-family: var(--font-sans);
  font-size: 0.6rem;
  letter-spacing: 0.14em;
  color: #5b4d36;
  margin-bottom: 0.45rem;
}

.gap-title {
  font-family: var(--font-serif);
  font-size: 1.12rem;
  margin: 0 0 0.4rem;
}

.gap-desc {
  font-family: var(--font-sans);
  font-size: 0.8rem;
  line-height: 1.5;
  color: #5b4d36;
  margin: 0 0 0.9rem;
}

.gap-action-btn {
  margin-top: auto;
  align-self: flex-start;
  background: none;
  border: none;
  border-bottom: 1px solid #1B2D1E;
  padding: 0.2rem 0;
  font-family: var(--font-sans);
  font-size: 0.66rem;
  font-weight: 600;
  letter-spacing: 0.14em;
  color: #1B2D1E;
  cursor: pointer;
}

/* Two column */
.two-col-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 1.5rem;
}

.season-table,
.palette-bars {
  background-color: #e7dac5;
  border: 1px solid rgba(69, 58, 38, 0.16);
  border-radius: 10px;
  padding: 1rem;
  display: flex;
  flex-direction: column;
  gap: 0.7rem;
}

.season-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 0.5rem;
  font-family: var(--font-sans);
  font-size: 0.78rem;
}

.st-name {
  font-weight: 600;
  min-width: 4.5rem;
}

.st-bars {
  display: flex;
  flex-wrap: wrap;
  gap: 0.35rem;
}

.st-pill {
  background-color: #f3ead9;
  padding: 0.18rem 0.48rem;
  border-radius: 4px;
  font-size: 0.68rem;
  color: #1B2D1E;
}

.st-pill.warn {
  background-color: rgba(122, 40, 40, 0.14);
  color: #7a2828;
  font-weight: 600;
}

.pal-row {
  display: flex;
  align-items: center;
  gap: 0.55rem;
  font-family: var(--font-sans);
  font-size: 0.76rem;
}

.pal-swatch {
  width: 12px;
  height: 12px;
  border-radius: 50%;
  border: 1px solid rgba(0, 0, 0, 0.25);
  flex-shrink: 0;
}

.pal-name {
  width: 6.8rem;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.pal-track {
  flex: 1;
  height: 6px;
  background-color: rgba(69, 58, 38, 0.12);
  border-radius: 999px;
  overflow: hidden;
}

.pal-fill {
  height: 100%;
  border-radius: 999px;
}

.pal-count {
  font-weight: 600;
  min-width: 1.4rem;
  text-align: right;
}

/* Simulator */
.simulator-box {
  background-color: #e7dac5;
  border: 1px solid rgba(69, 58, 38, 0.22);
  border-radius: 12px;
  padding: 1.3rem 1.4rem;
}

.sim-sub {
  font-family: var(--font-sans);
  font-size: 0.8rem;
  color: #5b4d36;
  margin: -0.4rem 0 1rem;
}

.sim-controls {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 0.85rem;
  margin-bottom: 1rem;
}

.sim-field {
  display: flex;
  flex-direction: column;
  gap: 0.3rem;
}

.sim-field label {
  font-family: var(--font-sans);
  font-size: 0.64rem;
  letter-spacing: 0.12em;
  text-transform: uppercase;
  color: #5b4d36;
  font-weight: 600;
}

.sim-field select {
  background-color: #f3ead9;
  border: 1px solid rgba(69, 58, 38, 0.2);
  border-radius: 6px;
  padding: 0.55rem 0.7rem;
  font-family: var(--font-sans);
  font-size: 0.84rem;
  color: #1B2D1E;
}

.sim-result {
  background-color: #f3ead9;
  border-radius: 8px;
  padding: 0.9rem 1.1rem;
}

.sim-metric {
  display: flex;
  align-items: center;
  gap: 0.9rem;
}

.sim-big-num {
  font-family: var(--font-serif);
  font-size: 2rem;
  color: #1B2D1E;
  line-height: 1;
}

.sim-metric-text {
  font-family: var(--font-sans);
  font-size: 0.84rem;
  color: #5b4d36;
}

.sim-chips {
  display: flex;
  flex-wrap: wrap;
  gap: 0.45rem;
  margin-top: 0.75rem;
  padding-top: 0.75rem;
  border-top: 1px dashed rgba(69, 58, 38, 0.2);
}

.sim-chip {
  background-color: #e7dac5;
  padding: 0.25rem 0.65rem;
  border-radius: 999px;
  font-family: var(--font-sans);
  font-size: 0.72rem;
  color: #1B2D1E;
}

.sim-chip.more {
  font-weight: 600;
}

@media (max-width: 768px) {
  .two-col-grid,
  .sim-controls {
    grid-template-columns: 1fr;
  }
  .score-banner {
    flex-direction: column;
    text-align: center;
  }
}
</style>
