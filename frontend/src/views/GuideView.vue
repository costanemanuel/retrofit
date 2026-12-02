<script setup>
// Style Guide — Rules of Fashion, Color Theory și Tips într-un singur tab, ca în aplicație.
// Rules și Colors sunt în site (lib/guide.js); Tips vin live de la backend (GET /api/rules).
// Pe PC capitolele stau câte două pe rând; pe telefon unul sub altul.
import { onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import AppIcon from '@/components/app/AppIcon.vue'
import { rulesApi } from '@/api'
import { photo } from '@/lib/assets'
import { COLOR_THEORY, RULES } from '@/lib/guide'

const route = useRoute()
const router = useRouter()
const NUMERALS = ['I', 'II', 'III', 'IV', 'V', 'VI', 'VII', 'VIII', 'IX', 'X']
const SECTIONS = [
  { value: 'rules', label: 'Rules' },
  { value: 'colors', label: 'Colors' },
  { value: 'tips', label: 'Tips' }
]

const section = ref(['rules', 'colors', 'tips'].includes(route.query.section) ? route.query.section : 'rules')
watch(() => route.query.section, (s) => { if (s) section.value = s })

function setSection(s) {
  section.value = s
  router.replace({ query: { section: s } })
  window.scrollTo({ top: 0, behavior: 'smooth' })
}

const open = ref(new Set())
const toggle = (key) => {
  const next = new Set(open.value)
  next.has(key) ? next.delete(key) : next.add(key)
  open.value = next
}

const tips = ref(null)
const tipsError = ref('')
onMounted(() => {
  rulesApi
    .list()
    .then((list) => (tips.value = [...list].sort((a, b) => String(a.ruleNumber).localeCompare(String(b.ruleNumber)))))
    .catch((e) => (tipsError.value = e.message || 'Could not load the tips.'))
})
</script>

<template>
  <div class="screen">
    <header class="stack" style="gap: 6px">
      <p class="kicker">The gentleman's handbook</p>
      <h1 class="title-xl page-title">Style Guide</h1>
    </header>

    <div class="segmented seg">
      <button v-for="s in SECTIONS" :key="s.value" type="button" :class="{ active: section === s.value }" @click="setSection(s.value)">
        {{ s.label }}
      </button>
    </div>

    <template v-if="section !== 'tips'">
      <p class="lead">
        {{ section === 'rules' ? 'Nine principles every well-dressed man learns first.' : 'How to combine colours with confidence — and why it works.' }}
      </p>
      <div class="chapters">
        <article v-for="(c, i) in section === 'rules' ? RULES : COLOR_THEORY" :key="c.title" class="glass-card chapter">
          <div class="chapter-image">
            <img :src="c.image" alt="" loading="lazy" />
            <span class="numeral">{{ NUMERALS[i] }}</span>
          </div>
          <div class="chapter-body">
            <p class="kicker">{{ c.kicker }}</p>
            <h2 class="chapter-title">{{ c.title }}</h2>
            <p class="chapter-lead">{{ c.lead }}</p>
            <div v-if="open.has(section + i)" class="chapter-more">
              <p v-for="p in c.body" :key="p.slice(0, 24)" class="paragraph">{{ p }}</p>
              <div class="practice">
                <span class="practice-label">IN PRACTICE</span>
                <p class="practice-text">{{ c.practice }}</p>
              </div>
            </div>
            <button class="read-more" type="button" @click="toggle(section + i)">
              {{ open.has(section + i) ? 'Show less' : 'Read the chapter' }}
              <AppIcon name="chevron-right" :size="16" :style="{ transform: `rotate(${open.has(section + i) ? -90 : 90}deg)` }" />
            </button>
          </div>
        </article>
      </div>
    </template>

    <template v-else>
      <div class="tips-hero">
        <img :src="photo('tips-overcoat')" alt="" />
        <div class="tips-hero-overlay">
          <h2 class="tips-hero-title">Master them first.</h2>
          <p class="tips-hero-text">Seven notes to study until they become instinct.</p>
        </div>
      </div>
      <div v-if="!tips && !tipsError" class="spinner"></div>
      <p v-if="tipsError" class="error-text">{{ tipsError }}</p>
      <div class="tips">
        <button v-for="t in tips || []" :key="t.id" type="button" class="glass-card tip" @click="toggle('tip' + t.id)">
          <span class="tip-number">{{ t.ruleNumber }}</span>
          <span class="tip-text">
            <span class="tip-title">{{ t.title }}</span>
            <span class="tip-short">{{ t.shortText }}</span>
            <span v-if="open.has('tip' + t.id)" class="paragraph">{{ t.detailedText }}</span>
          </span>
          <AppIcon name="chevron-right" :size="16" color="var(--muted)" :style="{ transform: `rotate(${open.has('tip' + t.id) ? -90 : 90}deg)` }" />
        </button>
      </div>
    </template>
  </div>
</template>

<style scoped>
.page-title { font-size: 38px; }
.chapters { display: flex; flex-direction: column; gap: 18px; }
.chapter { padding: 0; overflow: hidden; display: flex; flex-direction: column; }
.chapter-image { position: relative; background: var(--surface-alt); }
.chapter-image img { width: 100%; height: auto; }
.numeral {
  position: absolute;
  left: 14px;
  top: 14px;
  min-width: 44px;
  height: 44px;
  padding: 0 8px;
  border-radius: 22px;
  display: grid;
  place-items: center;
  background: rgba(27, 45, 30, 0.9);
  border: 1px solid rgba(229, 201, 155, 0.5);
  font-family: var(--serif);
  font-style: italic;
  font-size: 18px;
  color: var(--gold-light);
}
.chapter-body { padding: 18px; display: flex; flex-direction: column; gap: 8px; }
.chapter-title { margin: 0; font-family: var(--serif); font-style: italic; font-weight: 600; font-size: 26px; line-height: 1.25; color: var(--ink); }
.chapter-lead { margin: 0; font-weight: 500; font-size: 15px; line-height: 1.55; color: var(--text); }
.chapter-more { display: flex; flex-direction: column; gap: 10px; margin-top: 4px; animation: fadeUp 0.3s ease both; }
.paragraph { margin: 0; font-size: 14.5px; line-height: 1.6; color: var(--text); display: block; }
.practice {
  margin-top: 4px;
  padding: 14px;
  border-radius: 14px;
  background: rgba(27, 45, 30, 0.06);
  border-left: 3px solid var(--gold-light);
  display: flex;
  flex-direction: column;
  gap: 4px;
}
.practice-label { font-weight: 600; font-size: 10px; letter-spacing: 2.2px; color: #7a6048; }
.practice-text { margin: 0; font-family: var(--serif); font-style: italic; font-size: 16px; line-height: 1.45; color: var(--ink); }
.read-more {
  align-self: flex-start;
  display: inline-flex;
  align-items: center;
  gap: 6px;
  margin-top: 6px;
  padding: 6px 0;
  border: 0;
  background: none;
  font-weight: 600;
  font-size: 12.5px;
  letter-spacing: 1.4px;
  text-transform: uppercase;
  color: var(--ink);
  cursor: pointer;
}

.tips-hero { position: relative; height: 260px; border-radius: 24px; overflow: hidden; background: var(--surface-alt); }
.tips-hero img { width: 100%; height: 100%; object-fit: cover; object-position: top; }
.tips-hero-overlay { position: absolute; left: 0; right: 0; bottom: 0; padding: 18px; background: rgba(19, 33, 24, 0.55); }
.tips-hero-title { margin: 0; font-family: var(--serif); font-style: italic; font-weight: 600; font-size: 28px; color: #fff8ec; }
.tips-hero-text { margin: 4px 0 0; font-size: 14px; color: rgba(244, 238, 228, 0.85); }
.tips { display: flex; flex-direction: column; gap: 14px; }
.tip { display: flex; gap: 14px; text-align: left; cursor: pointer; width: 100%; font: inherit; }
.tip-number { width: 42px; flex-shrink: 0; font-family: var(--serif); font-style: italic; font-size: 30px; color: var(--gold-deep); }
.tip-text { flex: 1; display: flex; flex-direction: column; gap: 6px; }
.tip-title { font-family: var(--serif); font-weight: 600; font-size: 18px; line-height: 1.35; color: var(--ink); }
.tip-short { font-size: 14px; line-height: 1.5; color: var(--text); }

@media (min-width: 821px) {
  .seg { max-width: 460px; }
  .chapters { display: grid; grid-template-columns: repeat(2, 1fr); gap: 26px; align-items: start; }
  .tips-hero { height: 380px; }
  .tips-hero-overlay { padding: 28px; }
  .tips-hero-title { font-size: 40px; }
  .tips { display: grid; grid-template-columns: repeat(2, 1fr); gap: 18px; align-items: start; }
}
</style>
