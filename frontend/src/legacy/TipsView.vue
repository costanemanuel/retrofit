<script setup>
import { onBeforeUnmount, onMounted, ref } from 'vue'
import { RouterLink } from 'vue-router'
import { rulesApi } from '@/api'

/* Pozele editoriale */
import imgOvercoat from '@/assets/images/tips/brownovercoat.jpg'
import imgBrown from '@/assets/images/tips/brown.jpg'
import imgAccessories from '@/assets/images/tips/accesories2.jpg'

// Texte de rezervă în caz că serverul Java este offline sau DB e goală
const fallbackTips = [
  {
    num: '01',
    short: 'A skill',
    title: 'Dressing well is a skill.',
    text: 'It requires study, continuous practice, and a true understanding of the fundamental rules.',
    extra: 'Dressing well is akin to learning a language. You must master the grammar—fit, proportion, and color harmony—before attempting poetry. A man who understands these foundational rules can build a wardrobe that works effortlessly for any occasion, removing the daily stress of deciding what to wear.'
  },
  {
    num: '02',
    short: 'Timeless',
    title: 'Timeless pieces first.',
    text: 'Build a foundational, timeless wardrobe before investing in seasonal or eccentric pieces.',
    extra: 'Apply the "cost-per-wear" principle. A high-quality navy blazer or a perfectly fitted pair of worsted wool trousers might cost more upfront, but they will outlast fleeting trends. Quality fabrics age beautifully, while cheap materials degrade. Invest heavily in the pieces you will wear every week.'
  },
  {
    num: '03',
    short: 'Weather',
    title: 'Matching the weather.',
    text: 'An impeccable outfit becomes ridiculous if you ignore the temperature or the environment.',
    extra: 'Fabric dictates function. Linen, seersucker, and fresco wool breathe and keep you cool in July. Heavy flannel, tweed, and corduroy provide structure and warmth in December. Wearing a winter suit in summer, regardless of how well it fits, shows a lack of situational awareness and ruins your elegance.'
  },
  {
    num: '04',
    short: 'Copying',
    title: 'Copying to develop style.',
    text: 'Start by replicating successful looks; your personal signature will emerge organically over time.',
    extra: 'Find a style icon—be it Cary Grant, Gianni Agnelli, or a modern classicist—and study their proportions. Replicating classic looks provides a safe, proven framework. As you gain confidence and understand your own body, your personal signature will emerge naturally through small, deliberate details.'
  },
  {
    num: '05',
    short: 'Correction',
    title: 'Visual correction.',
    text: 'Use clothing as a tool to enhance your natural proportions, like high-waisted pants for added height.',
    extra: 'Tailoring is the art of optical illusion. High-rise trousers visually elongate the legs, while slightly wider lapels can broaden the shoulders and emphasize a masculine V-taper. Use clothing strategically to balance your natural geometry and frame your face, rather than trying to hide behind oversized garments.'
  },
  {
    num: '06',
    short: 'Contrast',
    title: 'Strategic contrast.',
    text: 'Contrast should provide overall structure to the outfit, not distract through a small, isolated point.',
    extra: 'Contrast directs the eye. A dark jacket worn over a light shirt draws the viewer\'s attention straight up to your face—the most important part of any human interaction. Avoid stark, loud contrasts in small accessories (like bright neon socks or a loud belt), which scatter attention downwards.'
  },
  {
    num: '07',
    short: 'The new',
    title: 'Do not fear the new.',
    text: 'Taking sartorial risks and experimenting becomes necessary, but only after absolute mastery of the basics.',
    extra: 'The Italians call it "Sprezzatura"—a studied, elegant carelessness. Leaving a cuff button undone, wearing a slightly asymmetric tie knot, or mixing formal and casual textures adds immense character. However, this nonchalance only works if your foundation (the fit and quality) is absolutely flawless.'
  }
]

// Array reactiv (va fi populat din DB sau din fallback)
const tips = ref([])

const shortLabels = ['A skill', 'Timeless', 'Weather', 'Copying', 'Correction', 'Contrast', 'The new']
const keywords = ['Grammar', 'Cost per wear', 'Fabric', 'Proportion', 'Contrast', 'Sprezzatura']

const openTip = ref(null)
const activeTip = ref(-1)

const toggleTip = (index) => {
  openTip.value = openTip.value === index ? null : index
}

const rootEl = ref(null)
const notesEl = ref(null)
const barEl = ref(null)
const railFillEl = ref(null)

let reduceMotion = false
let revealIO = null
let activeIO = null
let parallaxIO = null
let ticking = false
const parallaxMap = new Map()
const visibleFrames = new Set()

const goTo = (index) => {
  const el = rootEl.value?.querySelector(`.tip-item[data-index="${index}"]`)
  el?.scrollIntoView({ behavior: reduceMotion ? 'auto' : 'smooth', block: 'center' })
}

const goToNotes = () => {
  notesEl.value?.scrollIntoView({ behavior: reduceMotion ? 'auto' : 'smooth', block: 'start' })
}

const render = () => {
  ticking = false
  const vh = window.innerHeight
  const y = window.scrollY
  const max = document.documentElement.scrollHeight - vh

  if (barEl.value) {
    const p = max > 0 ? Math.min(1, Math.max(0, y / max)) : 0
    barEl.value.style.transform = `scaleX(${p.toFixed(4)})`
  }

  if (notesEl.value && railFillEl.value) {
    const r = notesEl.value.getBoundingClientRect()
    const p = Math.min(1, Math.max(0, (vh * 0.5 - r.top) / r.height))
    railFillEl.value.style.transform = `scaleY(${p.toFixed(4)})`
  }

  visibleFrames.forEach((frame) => {
    const img = parallaxMap.get(frame)
    if (!img) return
    const r = frame.getBoundingClientRect()
    const p = (r.top + r.height / 2 - vh / 2) / vh
    const speed = Number(img.dataset.parallax) || 30
    img.style.transform = `translate3d(0, ${(-p * speed).toFixed(1)}px, 0) scale(1.15)`
  })
}

const requestRender = () => {
  if (ticking) return
  ticking = true
  requestAnimationFrame(render)
}

// Funcția de fetch cu Fallback activat
const fetchStyleRules = async () => {
  try {
    const data = await rulesApi.list()
    if (data && data.length > 0) {
      tips.value = data.map((rule, index) => ({
        num: rule.ruleNumber,
        short: shortLabels[index] || 'Rule',
        title: rule.title,
        text: rule.shortText,
        extra: rule.detailedText
      }))
      return // Datele au fost luate cu succes din baza de date
    }
  } catch (error) {
    console.warn('Backend indisponibil. Folosim datele locale de rezervă.', error)
  }

  // Dacă a eșuat cererea sau baza de date e goală, afișăm textele originale
  tips.value = fallbackTips
}

onMounted(async () => {
  const root = rootEl.value
  if (!root) return

  reduceMotion = window.matchMedia('(prefers-reduced-motion: reduce)').matches

  await fetchStyleRules()

  setTimeout(() => {
    const revealEls = root.querySelectorAll('.reveal, .reveal-clip, .reveal-lines')
    if (reduceMotion) {
      revealEls.forEach((el) => el.classList.add('is-visible'))
    } else {
      revealIO = new IntersectionObserver((entries) => {
        entries.forEach((entry) => {
          if (entry.isIntersecting) {
            entry.target.classList.add('is-visible')
            revealIO.unobserve(entry.target)
          }
        })
      }, { threshold: 0.15 })
      revealEls.forEach((el) => revealIO.observe(el))
    }

    activeIO = new IntersectionObserver((entries) => {
      entries.forEach((entry) => {
        if (entry.isIntersecting) activeTip.value = Number(entry.target.dataset.index)
      })
    }, { rootMargin: '-40% 0px -55% 0px' })
    root.querySelectorAll('.tip-item').forEach((el) => activeIO.observe(el))

    if (!reduceMotion) {
      parallaxIO = new IntersectionObserver((entries) => {
        entries.forEach((entry) => {
          if (entry.isIntersecting) visibleFrames.add(entry.target)
          else visibleFrames.delete(entry.target)
        })
        requestRender()
      }, { rootMargin: '10% 0px' })

      root.querySelectorAll('[data-parallax]').forEach((img) => {
        const frame = img.parentElement
        parallaxMap.set(frame, img)
        parallaxIO.observe(frame)
      })
    }
  }, 100)

  window.addEventListener('scroll', requestRender, { passive: true })
  window.addEventListener('resize', requestRender)
  requestRender()
})

onBeforeUnmount(() => {
  revealIO?.disconnect()
  activeIO?.disconnect()
  parallaxIO?.disconnect()
  visibleFrames.clear()
  parallaxMap.clear()
  window.removeEventListener('scroll', requestRender)
  window.removeEventListener('resize', requestRender)
})
</script>

<template>
  <div ref="rootEl" class="tips-page">
    <div class="grain" aria-hidden="true"></div>
    <div ref="barEl" class="progress" aria-hidden="true"></div>

    <div class="page-container">

      <!-- ============ HERO ============ -->
      <header class="hero">
        <div class="hero-copy">
          <p class="hero-eyebrow reveal" style="--d: 0.05s">THE MANIFESTO</p>

          <h1 class="hero-title reveal-lines" style="--d: 0.15s">
            <span class="mask-line"><span class="t-italic">Style</span></span>
            <span class="mask-line"><span>Notes.</span></span>
          </h1>

          <p class="hero-desc reveal" style="--d: 0.55s">
            Seven definitive guidelines for the modern gentleman. Master these before breaking them.
          </p>

          <div class="hero-actions reveal" style="--d: 0.7s">
            <button type="button" class="btn-solid" @click="goToNotes">READ THE NOTES</button>
            <RouterLink to="/" class="btn-ghost">&larr; BACK TO CATALOG</RouterLink>
          </div>
        </div>

        <figure class="hero-plate">
          <div class="plate-frame">
            <div class="plate-img reveal-clip" style="--d: 0.25s">
              <img
                :src="imgOvercoat"
                data-parallax="30"
                style="--pos: center 20%"
                alt="A man in a brown overcoat"
                fetchpriority="high"
                decoding="async"
              />
            </div>
          </div>

          <!-- Sigiliu cu text rotitor -->
          <div class="badge" aria-hidden="true">
            <svg class="badge-ring" viewBox="0 0 120 120">
              <defs>
                <path id="tips-badge-circle" d="M60,60 m-46,0 a46,46 0 1,1 92,0 a46,46 0 1,1 -92,0" />
              </defs>
              <text>
                <textPath href="#tips-badge-circle" textLength="284" lengthAdjust="spacing">SEVEN NOTES • MASTER THEM FIRST •</textPath>
              </text>
            </svg>
            <span class="badge-mark">RF</span>
          </div>

          <figcaption class="plate-caption reveal" style="--d: 1.2s">Plate I. The brown overcoat.</figcaption>
        </figure>
      </header>

      <!-- ============ BANDA RULANTĂ ============ -->
      <div class="marquee" aria-hidden="true">
        <div class="marquee-track">
          <ul v-for="n in 4" :key="n" class="marquee-group">
            <li v-for="word in keywords" :key="word">{{ word }}</li>
          </ul>
        </div>
      </div>

      <!-- ============ SFATURILE ============ -->
      <section ref="notesEl" class="notes" id="notes">

        <!-- Indexul lipicios, legat de scroll -->
        <nav class="rail" aria-label="Index of notes">
          <div class="rail-track" aria-hidden="true">
            <div ref="railFillEl" class="rail-fill"></div>
          </div>
          <ol>
            <li v-for="(tip, index) in tips" :key="tip.num">
              <button
                type="button"
                class="rail-btn"
                :class="{ 'is-active': activeTip === index }"
                :aria-current="activeTip === index ? 'true' : undefined"
                @click="goTo(index)"
              >
                <span class="rail-num">{{ tip.num }}</span>
                <span class="rail-label">{{ tip.short }}</span>
              </button>
            </li>
          </ol>
        </nav>

        <div class="tips-list">
          <article
            v-for="(tip, index) in tips"
            :key="tip.num"
            class="tip-item"
            :class="{ 'is-active': activeTip === index }"
            :data-index="index"
          >
            <span class="tip-number" aria-hidden="true">{{ tip.num }}</span>

            <div class="tip-body">
              <h2 class="tip-title">{{ tip.title }}</h2>
              <p class="tip-text">{{ tip.text }}</p>

              <div :id="`tip-extra-${index}`" class="tip-extra" :class="{ 'is-open': openTip === index }">
                <div class="tip-extra-inner">
                  <p class="tip-extra-text">{{ tip.extra }}</p>
                </div>
              </div>

              <button
                type="button"
                class="more-btn"
                :class="{ 'is-open': openTip === index }"
                :aria-expanded="openTip === index"
                :aria-controls="`tip-extra-${index}`"
                @click="toggleTip(index)"
              >
                <span class="more-label">{{ openTip === index ? 'CLOSE DETAILS' : 'EXPLORE DEEPER' }}</span>
                <span class="more-line" aria-hidden="true"></span>
                <span class="more-icon" aria-hidden="true"></span>
              </button>
            </div>
          </article>
        </div>
      </section>

      <!-- ============ BANDA FOTO CU CITAT ============ -->
      <section class="band" aria-label="Pull quote">
        <div class="band-media">
          <img
            :src="imgBrown"
            data-parallax="30"
            style="--pos: center 30%"
            alt="A study in brown tones"
            loading="lazy"
            decoding="async"
          />
        </div>
        <div class="band-shade" aria-hidden="true"></div>

        <blockquote class="band-quote reveal-lines">
          <p>
            <span class="mask-line"><span>Elegance is not standing out,</span></span>
            <span class="mask-line"><span>but being remembered.</span></span>
          </p>
        </blockquote>

        <p class="band-caption">Plate II. A study in brown.</p>
      </section>

      <!-- ============ ÎNCHEIERE ============ -->
      <section class="closing">
        <div class="closing-copy reveal">
          <svg class="seal" viewBox="0 0 96 96" aria-hidden="true">
            <circle cx="48" cy="48" r="44" fill="none" stroke="currentColor" stroke-width="1" />
            <circle cx="48" cy="48" r="39" fill="none" stroke="currentColor" stroke-width=".5" />
            <text x="48" y="57" text-anchor="middle" font-family="'Playfair Display', Georgia, serif" font-size="26" fill="currentColor">RF</text>
          </svg>
          <h2 class="outro-title">The Foundation is Set.</h2>
          <p class="outro-text">
            Style is not born from excess, but from refined restraint. Take these notes, study them, and let them become instinct.
          </p>
          <RouterLink to="/" class="btn-solid">BACK TO CATALOG</RouterLink>
        </div>

        <figure class="closing-plate">
          <div class="closing-img reveal-clip">
            <img
              :src="imgAccessories"
              style="--pos: center"
              alt="Sartorial accessories"
              loading="lazy"
              decoding="async"
            />
          </div>
          <figcaption class="plate-caption closing-caption">Plate III. Details matter, but foundation is key.</figcaption>
        </figure>
      </section>

    </div>
  </div>
</template>

<style scoped>
.tips-page {
  --tips-cream: #f3ead9;
  --tips-paper: var(--bg, #e7dac5);
  --tips-ease: cubic-bezier(0.2, 0.8, 0.2, 1);
  --tips-ease-io: cubic-bezier(0.77, 0, 0.18, 1);

  width: 100%;
  min-height: calc(100vh - (var(--u) * 3.8));
  box-sizing: border-box;
}

.page-container {
  max-width: 90rem;
  margin: 0 auto;
  padding: 0 5% 4rem;
}

/* --- Grăunțe statice (fără animație, ca să nu încarce GPU-ul) --- */
.grain {
  position: fixed;
  inset: 0;
  pointer-events: none;
  z-index: 9999;
  opacity: 0.035;
  background-image: url("data:image/svg+xml,%3Csvg viewBox='0 0 200 200' xmlns='http://www.w3.org/2000/svg'%3E%3Cfilter id='noiseFilter'%3E%3CfeTurbulence type='fractalNoise' baseFrequency='0.85' numOctaves='3' stitchTiles='stitch'/%3E%3C/filter%3E%3Crect width='100%25' height='100%25' filter='url(%23noiseFilter)'/%3E%3C/svg%3E");
}

/* --- Bara de progres a paginii --- */
.progress {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  height: 2px;
  background: var(--green);
  transform-origin: left;
  transform: scaleX(0);
  z-index: 10000;
  pointer-events: none;
  will-change: transform;
}

/* =========================================================
   REVEAL (hero, citat, încheiere)
   ========================================================= */
.reveal {
  opacity: 0;
  transform: translateY(18px);
  transition:
    opacity 0.9s var(--tips-ease) var(--d, 0s),
    transform 0.9s var(--tips-ease) var(--d, 0s);
}

.reveal.is-visible {
  opacity: 1;
  transform: none;
}

.reveal-clip {
  clip-path: inset(0 0 100% 0);
  transition: clip-path 1.3s var(--tips-ease-io) var(--d, 0s);
}

.reveal-clip.is-visible {
  clip-path: inset(0 0 0 0);
}

/* Titluri pe linii mascate */
.mask-line {
  display: block;
  overflow: hidden;
  line-height: 1.02;
  padding: 0 0.1em 0.14em 0;
}

.mask-line + .mask-line {
  margin-top: -0.14em;
}

.mask-line > span {
  display: block;
  transform: translateY(108%);
  transition: transform 1.1s var(--tips-ease) var(--d, 0s);
}

.reveal-lines .mask-line:nth-child(2) > span {
  transition-delay: calc(var(--d, 0s) + 0.14s);
}

.reveal-lines.is-visible .mask-line > span {
  transform: none;
}

/* =========================================================
   HERO
   ========================================================= */
.hero {
  display: grid;
  grid-template-columns: minmax(0, 1.05fr) minmax(0, 0.95fr);
  align-items: center;
  gap: clamp(2.5rem, 6vw, 6rem);
  min-height: min(48rem, calc(100vh - 7rem));
  padding: clamp(2rem, 5vh, 4rem) 0 clamp(3rem, 7vh, 5rem);
}

.hero-eyebrow {
  font-family: var(--font-sans);
  font-size: 0.85rem;
  font-weight: 500;
  letter-spacing: 0.25em;
  color: var(--brown);
  margin: 0 0 1.6rem;
}

.hero-title {
  margin: 0 0 2.2rem;
  font-family: var(--font-serif);
  font-weight: 400;
  font-size: clamp(4.2rem, 10.5vw, 10.5rem);
  letter-spacing: -0.02em;
  color: var(--green);
}

.t-italic {
  font-style: italic;
}

.hero-title .mask-line:nth-child(2) {
  margin-left: clamp(1.5rem, 6vw, 6rem);
}

.hero-desc {
  font-family: var(--font-sans);
  font-size: 1.15rem;
  line-height: 1.7;
  color: var(--ink-soft);
  max-width: 26rem;
  margin: 0 0 2.6rem;
}

.hero-actions {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 1.2rem 2rem;
}

.btn-solid {
  display: inline-block;
  background: var(--green);
  color: var(--tips-cream);
  border: 0;
  padding: 1rem 1.8rem;
  font-family: var(--font-sans);
  font-size: 0.78rem;
  font-weight: 500;
  letter-spacing: 0.16em;
  text-decoration: none;
  cursor: pointer;
  transition: background 0.35s, transform 0.35s var(--tips-ease);
}

.btn-solid:hover {
  background: var(--brown);
  transform: translateY(-2px);
}

.btn-solid:focus-visible,
.btn-ghost:focus-visible,
.rail-btn:focus-visible {
  outline: 2px solid var(--green);
  outline-offset: 4px;
}

.btn-ghost {
  font-family: var(--font-sans);
  font-size: 0.78rem;
  letter-spacing: 0.16em;
  text-decoration: none;
  color: var(--ink-soft);
  border-bottom: 1px solid var(--frame);
  padding-bottom: 0.3rem;
  transition: color 0.3s, border-color 0.3s;
}

.btn-ghost:hover {
  color: var(--brown);
  border-color: var(--brown);
}

/* Placa foto (cadru dublu, ca pe pagina Rules) */
.hero-plate {
  position: relative;
  margin: 0;
  width: 100%;
  max-width: 34rem;
  justify-self: end;
}

.plate-frame {
  padding: 0.9rem;
  border: 1px solid var(--frame);
  background: color-mix(in srgb, var(--tips-cream) 35%, transparent);
  box-shadow: 0 40px 80px -40px rgba(60, 40, 15, 0.45);
}

.plate-img {
  overflow: hidden;
  aspect-ratio: 4 / 5;
}

.plate-img img,
.band-media img,
.closing-img img {
  display: block;
  width: 100%;
  height: 100%;
  object-fit: cover;
  object-position: var(--pos, center);
}

.plate-img img,
.band-media img {
  transform: scale(1.15);
  will-change: transform;
}

.plate-caption {
  margin: 1.2rem 0 0;
  font-family: var(--font-serif);
  font-style: italic;
  font-size: 0.95rem;
  color: var(--ink-soft);
}

/* Sigiliu rotitor */
.badge {
  position: absolute;
  left: -2.8rem;
  bottom: 4.2rem;
  width: 7.5rem;
  aspect-ratio: 1;
  display: grid;
  place-items: center;
  border-radius: 50%;
  background: var(--tips-paper);
  box-shadow: 0 0 0 1px var(--frame), 0 14px 30px -14px rgba(60, 40, 15, 0.5);
  animation: badge-in 0.9s var(--tips-ease) 1s both;
}

.badge-ring {
  position: absolute;
  inset: 0.3rem;
  width: calc(100% - 0.6rem);
  height: calc(100% - 0.6rem);
  animation: spin 30s linear infinite;
}

.badge-ring text {
  font-family: var(--font-sans);
  font-size: 8.4px;
  font-weight: 500;
  fill: var(--brown);
}

.badge-mark {
  font-family: var(--font-serif);
  font-style: italic;
  font-size: 1.7rem;
  color: var(--green);
}

@keyframes spin {
  to { transform: rotate(360deg); }
}

@keyframes badge-in {
  from { opacity: 0; transform: scale(0.6) rotate(-25deg); }
  to { opacity: 1; transform: none; }
}

/* =========================================================
   BANDA RULANTĂ
   ========================================================= */
.marquee {
  overflow: hidden;
  border-top: 1px solid var(--line);
  border-bottom: 1px solid var(--line);
  padding: 1.3rem 0;
  margin-bottom: clamp(4rem, 8vw, 7rem);
  -webkit-mask-image: linear-gradient(90deg, transparent, #000 8%, #000 92%, transparent);
  mask-image: linear-gradient(90deg, transparent, #000 8%, #000 92%, transparent);
}

.marquee-track {
  display: flex;
  width: max-content;
  animation: marquee 50s linear infinite;
}

.marquee:hover .marquee-track {
  animation-play-state: paused;
}

.marquee-group {
  display: flex;
  flex-shrink: 0;
  margin: 0;
  padding: 0;
  list-style: none;
}

.marquee-group li {
  display: flex;
  align-items: center;
  gap: 2.4rem;
  margin-right: 2.4rem;
  white-space: nowrap;
  font-family: var(--font-serif);
  font-style: italic;
  font-size: clamp(1.6rem, 3vw, 2.5rem);
  color: var(--green);
}

/* Fiecare al doilea cuvânt e doar contur, ca numerele mari */
.marquee-group li:nth-child(even) {
  color: transparent;
  -webkit-text-stroke: 1px var(--green);
}

.marquee-group li::after {
  content: '';
  flex: none;
  width: 0.45rem;
  height: 0.45rem;
  background: var(--brown);
  transform: rotate(45deg);
}

@keyframes marquee {
  to { transform: translateX(-50%); }
}

/* =========================================================
   SFATURILE + INDEXUL
   ========================================================= */
.notes {
  display: grid;
  grid-template-columns: 13rem minmax(0, 1fr);
  gap: clamp(2rem, 5vw, 5rem);
  align-items: start;
  scroll-margin-top: 5rem;
}

.rail {
  position: sticky;
  top: 7rem;
  padding-left: 1.6rem;
}

.rail-track {
  position: absolute;
  left: 0;
  top: 0;
  bottom: 0;
  width: 1px;
  background: var(--line);
}

.rail-fill {
  position: absolute;
  left: -1px;
  top: 0;
  width: 3px;
  height: 100%;
  background: var(--green);
  transform-origin: top;
  transform: scaleY(0);
  will-change: transform;
}

.rail ol {
  display: grid;
  gap: 0.2rem;
  margin: 0;
  padding: 0;
  list-style: none;
}

.rail-btn {
  display: flex;
  align-items: baseline;
  gap: 0.9rem;
  width: 100%;
  padding: 0.5rem 0;
  background: none;
  border: 0;
  cursor: pointer;
  text-align: left;
  color: var(--ink-soft);
  opacity: 0.5;
  transition: opacity 0.4s, color 0.4s, transform 0.5s var(--tips-ease);
}

.rail-btn:hover {
  opacity: 0.85;
}

.rail-btn.is-active {
  opacity: 1;
  color: var(--green);
  transform: translateX(0.4rem);
}

.rail-num {
  font-family: var(--font-serif);
  font-style: italic;
  font-variant-numeric: lining-nums;
  font-size: 1.15rem;
  min-width: 1.6rem;
}

.rail-label {
  font-family: var(--font-sans);
  font-size: 0.72rem;
  font-weight: 500;
  letter-spacing: 0.15em;
  text-transform: uppercase;
}

/* --- Lista --- */
.tips-list {
  min-width: 0;
}

.tip-item {
  display: grid;
  grid-template-columns: clamp(5.5rem, 11vw, 10rem) minmax(0, 1fr);
  gap: clamp(1rem, 3vw, 3rem);
  padding: clamp(2.5rem, 5vw, 4rem) 0;
  border-top: 1px solid var(--line);
}

.tip-item:last-child {
  border-bottom: 1px solid var(--line);
}

.tip-number {
  align-self: start;
  font-family: var(--font-serif);
  font-style: italic;
  font-variant-numeric: lining-nums;
  font-size: clamp(4rem, 8vw, 7.5rem);
  line-height: 0.8;
  color: transparent;
  -webkit-text-stroke: 1px color-mix(in srgb, var(--brown) 55%, transparent);
  transition: color 0.7s var(--tips-ease), -webkit-text-stroke-color 0.7s var(--tips-ease);
}

.tip-item.is-active .tip-number {
  color: var(--green);
  -webkit-text-stroke-color: var(--green);
}

.tip-title {
  margin: 0 0 1.1rem;
  font-family: var(--font-serif);
  font-weight: 400;
  font-size: clamp(1.9rem, 3.2vw, 2.7rem);
  line-height: 1.1;
  color: var(--ink);
  transition: color 0.6s;
}

.tip-item.is-active .tip-title {
  color: var(--green);
}

.tip-text {
  max-width: 36rem;
  margin: 0;
  font-family: var(--font-sans);
  font-size: 1.1rem;
  line-height: 1.7;
  color: var(--ink-soft);
}

/* Detaliile care se deschid */
.tip-extra {
  display: grid;
  grid-template-rows: 0fr;
  transition: grid-template-rows 0.55s var(--tips-ease);
}

.tip-extra.is-open {
  grid-template-rows: 1fr;
}

.tip-extra-inner {
  min-height: 0;
  overflow: hidden;
  opacity: 0;
  transition: opacity 0.45s;
}

.tip-extra.is-open .tip-extra-inner {
  opacity: 1;
  transition-delay: 0.12s;
}

.tip-extra-text {
  max-width: 36rem;
  margin: 1.5rem 0 0;
  font-family: var(--font-sans);
  font-size: 1.02rem;
  line-height: 1.7;
  color: var(--ink);
}

.tip-extra-text::first-letter {
  float: left;
  font-family: var(--font-serif);
  font-size: 4em;
  font-style: normal;
  line-height: 0.85;
  padding: 0.05em 0.12em 0 0;
  color: var(--green);
}

/* Butonul: text + linie care crește + cerc cu plus/minus */
.more-btn {
  display: flex;
  align-items: center;
  gap: 1rem;
  width: 100%;
  max-width: 36rem;
  margin-top: 1.7rem;
  padding: 0;
  background: none;
  border: 0;
  cursor: pointer;
  font-family: var(--font-sans);
  font-size: 0.75rem;
  font-weight: 500;
  letter-spacing: 0.15em;
  color: var(--brown);
  text-align: left;
}

.more-line {
  position: relative;
  flex: 1;
  height: 1px;
  background: var(--line);
}

.more-line::after {
  content: '';
  position: absolute;
  inset: 0;
  background: var(--brown);
  transform: scaleX(0);
  transform-origin: left;
  transition: transform 0.6s var(--tips-ease);
}

.more-btn:hover .more-line::after,
.more-btn.is-open .more-line::after {
  transform: scaleX(1);
}

.more-icon {
  position: relative;
  flex: none;
  width: 2.5rem;
  height: 2.5rem;
  border: 1px solid var(--brown);
  border-radius: 50%;
  transition: background 0.35s, border-color 0.35s, transform 0.5s var(--tips-ease);
}

.more-icon::before,
.more-icon::after {
  content: '';
  position: absolute;
  top: 50%;
  left: 50%;
  width: 0.8rem;
  height: 1px;
  background: var(--brown);
  transition: background 0.35s, transform 0.5s var(--tips-ease);
}

.more-icon::before {
  transform: translate(-50%, -50%);
}

.more-icon::after {
  transform: translate(-50%, -50%) rotate(90deg);
}

.more-btn:hover .more-icon {
  background: var(--green);
  border-color: var(--green);
}

.more-btn:hover .more-icon::before,
.more-btn:hover .more-icon::after {
  background: var(--tips-cream);
}

.more-btn.is-open .more-icon::after {
  transform: translate(-50%, -50%) rotate(0deg);
}

.more-btn:focus-visible .more-icon {
  outline: 2px solid var(--green);
  outline-offset: 4px;
}

/* =========================================================
   BANDA FOTO + CITAT
   ========================================================= */
.band {
  position: relative;
  display: flex;
  align-items: flex-end;
  min-height: clamp(26rem, 72vh, 44rem);
  margin: clamp(4rem, 8vw, 7rem) 0;
  padding: clamp(1.5rem, 4vw, 4rem);
  overflow: hidden;
  isolation: isolate;
}

.band-media {
  position: absolute;
  inset: 0;
  overflow: hidden;
  z-index: -2;
}

.band-shade {
  position: absolute;
  inset: 0;
  z-index: -1;
  background:
    linear-gradient(100deg, rgba(18, 26, 20, 0.8) 0%, rgba(18, 26, 20, 0.45) 55%, rgba(18, 26, 20, 0.12) 100%),
    linear-gradient(0deg, rgba(18, 26, 20, 0.45) 0%, transparent 45%);
}

.band-quote {
  margin: 0;
  max-width: 48rem;
}

.band-quote p {
  margin: 0;
  font-family: var(--font-serif);
  font-style: italic;
  font-size: clamp(2.2rem, 5vw, 4.6rem);
  line-height: 1.05;
  color: var(--tips-cream);
}

.band-caption {
  position: absolute;
  right: clamp(1.5rem, 4vw, 4rem);
  bottom: clamp(1.5rem, 4vw, 4rem);
  margin: 0;
  font-family: var(--font-serif);
  font-style: italic;
  font-size: 0.9rem;
  color: color-mix(in srgb, var(--tips-cream) 80%, transparent);
}

/* =========================================================
   ÎNCHEIERE
   ========================================================= */
.closing {
  display: grid;
  grid-template-columns: minmax(0, 1fr) minmax(0, 28rem);
  align-items: center;
  gap: clamp(2.5rem, 6vw, 6rem);
  padding: 1rem 0 clamp(3rem, 6vw, 5rem);
}

.closing-copy {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
}

.seal {
  width: 5rem;
  height: 5rem;
  margin-bottom: 2rem;
  color: var(--brown);
}

.outro-title {
  margin: 0 0 1.5rem;
  font-family: var(--font-serif);
  font-style: italic;
  font-weight: 400;
  font-size: clamp(2.4rem, 4.5vw, 3.6rem);
  line-height: 1.05;
  color: var(--green);
}

.outro-text {
  max-width: 30rem;
  margin: 0 0 2.4rem;
  font-family: var(--font-sans);
  font-size: 1.1rem;
  line-height: 1.7;
  color: var(--ink-soft);
}

.closing-plate {
  position: relative;
  margin: 0;
}

/* Cadrul decalat din spatele pozei */
.closing-plate::before {
  content: '';
  position: absolute;
  inset: 0;
  border: 1px solid var(--brown);
  transform: translate(1.1rem, 1.1rem);
}

.closing-img {
  position: relative;
  z-index: 1;
  overflow: hidden;
  aspect-ratio: 4 / 5;
  background: var(--tips-paper);
}

.closing-img img {
  transition: transform 1.4s var(--tips-ease);
}

.closing-plate:hover .closing-img img {
  transform: scale(1.04);
}

.closing-caption {
  position: relative;
  z-index: 1;
  text-align: right;
  margin-top: 2rem;
}

/* =========================================================
   RESPONSIVE
   ========================================================= */
@media (max-width: 960px) {
  .hero {
    grid-template-columns: 1fr;
    min-height: auto;
  }

  .hero-plate {
    justify-self: center;
    max-width: 30rem;
  }

  .notes {
    grid-template-columns: 1fr;
  }

  .rail {
    display: none;
  }

  .closing {
    grid-template-columns: 1fr;
  }

  .closing-plate {
    max-width: 28rem;
  }
}

@media (max-width: 600px) {
  .tip-item {
    grid-template-columns: 1fr;
    gap: 1.2rem;
  }

  .tip-number {
    font-size: 4rem;
  }

  .badge {
    left: -0.6rem;
    bottom: 3.6rem;
    width: 5.6rem;
  }

  .closing-plate::before {
    transform: translate(0.7rem, 0.7rem);
  }
}

/* =========================================================
   MIȘCARE REDUSĂ
   ========================================================= */
@media (prefers-reduced-motion: reduce) {
  .reveal,
  .reveal-clip,
  .reveal-lines .mask-line > span {
    opacity: 1;
    transform: none;
    clip-path: none;
    transition: none;
  }

  .marquee-track,
  .badge-ring,
  .badge {
    animation: none;
  }

  .plate-img img,
  .band-media img {
    transform: none;
  }

  .closing-img img,
  .tip-extra,
  .more-line::after {
    transition: none;
  }
}
</style>

<!-- ==========================================================================
     TELEFON: pozele apar direct, fără animația de „cortină” și fără parallax.
     (Pe unele telefoane poza rămânea ascunsă sub cortină.)
     ========================================================================== -->
<style scoped>
@media (max-width: 768px) {
  .reveal-clip {
    clip-path: none !important;
    transition: none;
  }

  .plate-img img,
  .band-media img {
    transform: none !important;
  }
}
</style>
