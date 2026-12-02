<script setup>
import { ref, reactive, onMounted, onBeforeUnmount } from 'vue'
import { RouterLink, useRoute} from 'vue-router'
const route = useRoute()

/* Poza ta nouă cu roata culorilor.
   Notă: Din captura ta de ecran, am văzut că ai salvat-o în "photos2".
   Dacă folderul e photos2, folosește '@/assets/images/color/colorwheel.png' */
import imgWheel from '@/assets/images/color/colorwheel.png'
import imgHarmony from '@/assets/images/color/analogueandcomplementary.jpg' // Placeholder pentru Regula 2
import imgSkin from '@/assets/images/color/skintone.jpg' // Placeholder pentru Regula 3

/* ==========================================================================
   CONȚINUTUL REZUMAT ȘI STRUCTURAT
   ========================================================================== */
const tips = [
  {
    n: 1,
    numeral: 'I',
    kicker: 'The Basics',
    title: 'The Colour Wheel',
    lead: 'Mastering your wardrobe begins with understanding the wheel: primary, secondary, and intermediate shades.',
    body: [
      'The familiar red and blue are your primary anchors. Yellow is also primary but requires caution depending on your skin tone.',
      'Grey, of various shades, is not technically a colour, but rather a variation between black and white. Because it lacks a true hue, it acts as the perfect neutral canvas. Just about anything pairs flawlessly with grey.'
    ],
    practice: 'Use grey as your foundational neutral when experimenting with brighter primary colours.',
    img: imgWheel,
    alt: 'The Sartorial Color Wheel showing primary and secondary relationships',
    ar: '1 / 1',
    caption: 'Primary, secondary, and intermediate colours.',
  },
  {
    n: 2,
    numeral: 'II',
    kicker: 'Analogous & Complementary',
    title: 'Harmonious Combinations',
    lead: 'Balance is achieved by knowing exactly when to blend in and when to contrast.',
    body: [
      'Analogous colours sit next to each other on the wheel (e.g., navy jacket with royal blue trousers, or charcoal with dove grey). They belong to the same family, creating a subtle and highly sophisticated harmony.',
      'Complementary colours sit opposite each other (e.g., deep burgundy tie with a forest green suit) and make a striking, bold statement. However, never combine shades that are almost identical—always ensure a clear contrast in lightness and darkness.'
    ],
    practice: 'Stick to analogous shades for everyday elegance. Use complementary colours for bold statements.',
    img: imgHarmony,
    alt: 'Examples of harmonious outfit combinations',
    ar: '736 / 1104',
    caption: 'Mastering analogous and complementary pairing.',
  },
  {
    n: 3,
    numeral: 'III',
    kicker: 'Matching Your Complexion',
    title: 'The Importance of Skin Tone',
    lead: 'The level of contrast in your outfit should always mimic the natural contrast between your hair and skin.',
    body: [
      'High contrast features (dark hair, fair skin) allow for stark pairings like midnight blue and crisp white. Lower contrast features require richer, analogous combinations (mid-grey with pale blue) to keep the face centre-stage.',
      'If you have cool undertones, deep navy, charcoal, and olive will enhance your complexion. For warm undertones, earthy shades like camel, chocolate brown, and forest green are exceptionally flattering.'
    ],
    practice: 'Match your outfit’s contrast to your face, and align your wardrobe with your warm or cool undertones.',
    img: imgSkin,
    alt: 'Man demonstrating skin tone color matching',
    ar: '735 / 1105',
    caption: 'Aligning fabrics with natural complexion.',
  }
]

/* ==========================================================================
   LOGICA & INTERSECTION OBSERVER (Păstrată stabilă și fluidă)
   ========================================================================== */
const rootEl = ref(null)
const active = ref(-1)
const shown = reactive({})

let revealObserver = null
let spyObserver = null
let scroller = null
let reduceMotion = false

function go(selector) {
  const target = rootEl.value?.querySelector(selector)
  target?.scrollIntoView({ behavior: reduceMotion ? 'auto' : 'smooth', block: 'start' })
}

onMounted(() => {
  const root = rootEl.value
  if (!root) return

  reduceMotion = window.matchMedia('(prefers-reduced-motion: reduce)').matches
  const screens = root.querySelectorAll('[data-key]')
  const hasObserver = 'IntersectionObserver' in window

  scroller = root.closest('.page-content')

  // 1. Dacă venim cu #hash (ex: #rule-1, #rule-9, #tip-1), poziționăm instantaneu ÎNAINTE de observere
  let initialTarget = null
  if (route.hash) {
    initialTarget = root.querySelector(route.hash)
    if (initialTarget && scroller) {
      scroller.style.scrollSnapType = 'none'
      scroller.scrollTop = initialTarget.offsetTop
    }
  }

  if (scroller) {
    requestAnimationFrame(() => {
      // Pe PC paginile „se așază” singure pe fiecare secțiune; pe telefon scroll-ul rămâne liber
      scroller.style.scrollSnapType = window.matchMedia('(max-width: 768px)').matches ? 'none' : 'y proximity'
    })
  }

  // 2. Pornim observer-ele abia după ce poziția de start este fixată
  if (reduceMotion || !hasObserver) {
    screens.forEach((el) => {
      shown[el.dataset.key] = true
    })
  } else {
    revealObserver = new IntersectionObserver(
      (entries) => {
        for (const entry of entries) {
          if (!entry.isIntersecting) continue
          // Ignorăm ținta inițială în observer pentru că o animăm controlat mai jos
          if (entry.target === initialTarget) {
            revealObserver.unobserve(entry.target)
            continue
          }
          shown[entry.target.dataset.key] = true
          revealObserver.unobserve(entry.target)
        }
      },
      { threshold: 0.2 },
    )
    screens.forEach((el) => revealObserver.observe(el))

    // Pornim cortina și textul pe secțiunea țintă după primul frame (identic cu TipsView)
    if (initialTarget) {
      const key = initialTarget.dataset.key
      requestAnimationFrame(() => {
        requestAnimationFrame(() => {
          shown[key] = true
        })
      })
    }
  }

  if (hasObserver) {
    spyObserver = new IntersectionObserver(
      (entries) => {
        for (const entry of entries) {
          if (entry.isIntersecting) active.value = Number(entry.target.dataset.spy)
        }
      },
      { rootMargin: '-45% 0px -45% 0px' },
    )
    screens.forEach((el) => spyObserver.observe(el))
  }
})

onBeforeUnmount(() => {
  revealObserver?.disconnect()
  spyObserver?.disconnect()
  if (scroller) scroller.style.scrollSnapType = ''
})
</script>

<template>
  <div ref="rootEl" class="rules-page">

    <!-- EFECTUL DE FILM GRANULAT (VINTAGE NOISE) -->
    <div class="vintage-noise" aria-hidden="true"></div>

    <!-- INDICATOR LATERAL -->
    <nav class="rail" :class="{ visible: active >= 0 && active < tips.length }" aria-label="Jump to a section">
      <button
        v-for="(r, i) in tips"
        :key="r.n"
        type="button"
        class="rail-btn"
        :class="{ on: active === i }"
        :aria-label="`Tip ${r.numeral}: ${r.title}`"
        :aria-current="active === i ? 'true' : undefined"
        @click="go(`#tip-${r.n}`)"
      >
        <span class="rail-no">{{ r.numeral }}</span>
        <span class="rail-tick"></span>
      </button>
    </nav>

    <!-- INTRODUCERE -->
    <header class="screen intro" :class="{ 'is-in': shown.intro }" data-key="intro" data-spy="-1">
      <div class="intro-layout">
        <div class="intro-copy">
          <h1 class="intro-title">
            <span class="wipe line-1">Colour</span>
            <span class="wipe line-2">Theory.</span>
          </h1>
          <p class="intro-sub rv">
            Mastering the visual language of menswear through analogous blends, bold contrasts, and skin tone harmony.
          </p>
          <p class="scroll-hint rv">
            <span class="scroll-line"></span>
            Scroll to explore the theory
          </p>
        </div>
      </div>
    </header>

    <!-- CELE 3 SECȚIUNI -->
    <section
      v-for="(r, i) in tips"
      :id="`tip-${r.n}`"
      :key="r.n"
      class="screen rule"
      :class="{ flip: i % 2 === 1, 'is-in': shown[r.n] }"
      :data-key="r.n"
      :data-spy="i"
      :aria-labelledby="`tip-${r.n}-title`"
      :style="{ '--ar': r.ar }"
    >
      <div class="layout">
        <figure class="plate-wrap">
          <div class="plate">
            <div class="plate-frame">
              <img
                class="plate-img"
                :src="r.img"
                :alt="r.alt"
                decoding="async"
              />
            </div>
          </div>
          <figcaption class="plate-caption rv">
            <span class="cap-no">Fig {{ r.numeral }}.</span> {{ r.caption }}
          </figcaption>
        </figure>

        <div class="copy">
          <p class="rule-label rv">
            <span class="rule-no">Part {{ r.n }}</span>
            <span class="rule-line"></span>
            <span class="rule-kicker">{{ r.kicker }}</span>
          </p>
          <h2 :id="`tip-${r.n}-title`" class="rule-title wipe">{{ r.title }}.</h2>
          <div class="divider"></div>
          <p class="lead rv">{{ r.lead }}</p>
          <div class="body rv">
            <p v-for="(para, k) in r.body" :key="k">{{ para }}</p>
          </div>
          <p class="practice rv">
            <span class="practice-label">In practice</span>
            {{ r.practice }}
          </p>
        </div>
      </div>
    </section>

    <!-- FINAL -->
    <footer class="screen outro" :class="{ 'is-in': shown.outro }" data-key="outro" :data-spy="tips.length">
      <div class="outro-inner">
        <svg class="seal" viewBox="0 0 96 96" aria-hidden="true">
          <circle class="seal-ring" cx="48" cy="48" r="44" pathLength="1" fill="none" stroke="currentColor" stroke-width="1" />
          <circle class="seal-ring thin" cx="48" cy="48" r="39" pathLength="1" fill="none" stroke="currentColor" stroke-width=".5" />
          <text class="seal-text" x="48" y="57" text-anchor="middle" font-family="'Playfair Display', Georgia, serif" font-size="26" fill="currentColor">RF</text>
        </svg>
        <h2 class="outro-title wipe">Master the palette.</h2>
        <p class="outro-sub rv">Color is the strongest visual statement. Use it with intent.</p>
        <div class="outro-actions rv">
          <RouterLink to="/rules" class="btn btn-solid">&larr; Back to Rules</RouterLink>
          <RouterLink to="/" class="btn btn-ghost">Home</RouterLink>
        </div>
      </div>
    </footer>
  </div>
</template>

<style scoped>
/* ==========================================================================
   NOISE (VINTAGE FILM GRAIN)
   ========================================================================== */
.vintage-noise {
  position: fixed;
  top: 0; left: 0; right: 0; bottom: 0;
  pointer-events: none;
  z-index: 9999;
  opacity: 0.04;
  background-image: url("data:image/svg+xml,%3Csvg viewBox='0 0 200 200' xmlns='http://www.w3.org/2000/svg'%3E%3Cfilter id='noiseFilter'%3E%3CfeTurbulence type='fractalNoise' baseFrequency='0.85' numOctaves='3' stitchTiles='stitch'/%3E%3C/filter%3E%3Crect width='100%25' height='100%25' filter='url(%23noiseFilter)'/%3E%3C/svg%3E");
  animation: noiseAnimation 0.2s infinite;
}

@keyframes noiseAnimation {
  0% { transform: translate(0, 0); }
  10% { transform: translate(-5%, -5%); }
  20% { transform: translate(-10%, 5%); }
  30% { transform: translate(5%, -10%); }
  40% { transform: translate(-5%, 15%); }
  50% { transform: translate(-10%, 5%); }
  60% { transform: translate(15%, 0); }
  70% { transform: translate(0, 15%); }
  80% { transform: translate(3%, 35%); }
  90% { transform: translate(-10%, 10%); }
  100% { transform: translate(0, 0); }
}

/* ==========================================================================
   1. STRUCTURA GENERALĂ
   ========================================================================== */
.rules-page {
  --page-h: calc(100vh - (var(--u) * 3.8));
  --plate-h: max(20rem, min(calc(var(--page-h) - 9rem), 47.5rem));
  width: 100%;
  color: var(--ink);
}

.screen {
  position: relative;
  width: 100%;
  min-height: var(--page-h);
  box-sizing: border-box;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 2rem 5%;
  overflow: hidden;
  scroll-snap-align: start;
}

.rule::before,
.outro::before {
  content: '';
  position: absolute;
  top: 0;
  left: 2.83%;
  right: 2.83%;
  height: 1px;
  background: var(--line);
  opacity: 0.7;
}

.layout {
  position: relative;
  z-index: 1;
  width: 100%;
  max-width: 72rem;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: clamp(2rem, 6vw, 6rem);
}

.flip .layout {
  flex-direction: row-reverse;
}

/* ==========================================================================
   2. INTRODUCERE
   ========================================================================== */
.intro-layout {
  width: 100%;
  max-width: 40rem;
  text-align: center;
  display: flex;
  flex-direction: column;
  align-items: center;
}

.intro-title {
  font-family: var(--font-serif);
  font-style: italic;
  font-weight: 500;
  font-size: clamp(3rem, 7vw, 5.6rem);
  line-height: 1;
  letter-spacing: 0.03em;
  word-spacing: 0.15em;
  color: var(--green);
  margin: 0 0 1.6rem;
}

.intro-title .wipe {
  display: block;
  padding-bottom: 0.08em;
}

.intro-sub {
  font-family: var(--font-sans);
  font-size: 1.08rem;
  line-height: 1.65;
  color: var(--ink-soft);
  max-width: 30rem;
  margin: 0 auto 3rem;
}

.scroll-hint {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 0.9rem;
  margin: 0;
  font-family: var(--font-sans);
  font-size: 0.8rem;
  letter-spacing: 0.08em;
  color: var(--brown);
}

.scroll-line {
  position: relative;
  width: 1px;
  height: 3.5rem;
  background: var(--line);
  overflow: hidden;
}

.scroll-line::after {
  content: '';
  position: absolute;
  left: 0;
  top: 0;
  width: 1px;
  height: 40%;
  background: var(--brown);
  animation: drip 2.4s cubic-bezier(0.6, 0, 0.3, 1) infinite;
}

/* ==========================================================================
   3. POZA & EFECTUL DE CORTINĂ
   ========================================================================== */
.plate-wrap {
  margin: 0;
  flex: 0 0 auto;
  display: flex;
  flex-direction: column;
  gap: 1.15rem;
}

.plate {
  position: relative;
  height: var(--plate-h);
  aspect-ratio: var(--ar);
}

.plate::before {
  content: '';
  position: absolute;
  inset: 0;
  box-shadow: 0 32px 60px -28px rgba(27, 24, 20, 0.5);
  opacity: 0;
  transition: opacity 1.2s ease 0.5s;
}

.plate::after {
  content: '';
  position: absolute;
  inset: -10px;
  border: 1px solid var(--line);
  pointer-events: none;
  opacity: 0;
  transition: opacity 1s ease 1.1s;
}

.plate-frame {
  position: absolute;
  inset: 0;
  overflow: hidden;
  border: 1px solid var(--frame);
  box-sizing: border-box;
}

.plate-img {
  width: 100%;
  height: 100%;
  display: block;
  object-fit: cover;
  /* Pentru roata culorilor, ajustăm puțin filtrul ca să nu fie prea închisă */
  filter: contrast(1.02) sepia(0.02);
  transform: scale(1.14);
  transition: transform 2s cubic-bezier(0.2, 0.7, 0.2, 1);
}



.is-in .plate-img {
  transform: scale(1);
}

.is-in .plate:hover .plate-img {
  transform: scale(1.035);
}

.is-in .plate::before,
.is-in .plate::after {
  opacity: 1;
}

.plate-caption {
  width: 0;
  min-width: 100%;
  margin: 0;
  font-family: var(--font-serif);
  font-style: italic;
  font-size: 0.86rem;
  line-height: 1.4;
  color: var(--ink-soft);
}

.cap-no {
  color: var(--brown);
}

/* ==========================================================================
   4. TEXTUL REGULII
   ========================================================================== */
.copy {
  position: relative;
  flex: 1 1 0;
  min-width: 0;
  max-width: 33rem;
}

.rule-label {
  display: flex;
  align-items: center;
  gap: 0.9rem;
  margin: 0 0 0.9rem;
}

.rule-no {
  font-family: var(--font-sans);
  font-weight: 500;
  font-size: 0.78rem;
  letter-spacing: 0.22em;
  text-transform: uppercase;
  color: var(--brown);
}

.rule-line {
  flex: 0 0 2.2rem;
  height: 1px;
  background: var(--line);
}

.rule-kicker {
  font-family: var(--font-sans);
  font-style: italic;
  font-size: 0.9rem;
  color: var(--ink-soft);
}

.rule-title {
  font-family: var(--font-serif);
  font-style: italic;
  font-weight: 500;
  font-size: clamp(2.3rem, 3.6vw + 0.6rem, 3.5rem);
  line-height: 1.05;
  letter-spacing: 0.01em;
  text-wrap: balance;
  color: var(--green);
  margin: 0 0 1.1rem;
}

.divider {
  width: 3.75rem;
  height: 1px;
  background: var(--line);
  margin: 0 0 1.4rem;
  transform: scaleX(0);
  transform-origin: left;
  transition: transform 1s ease 0.7s;
}

.lead {
  font-family: var(--font-serif);
  font-style: italic;
  font-weight: 500;
  font-size: 1.25rem;
  line-height: 1.45;
  color: var(--ink-soft);
  border-left: 3px solid var(--brown);
  padding-left: 1.2rem;
  margin: 0 0 1.3rem;
}

.body {
  font-family: var(--font-sans);
  font-size: 1.02rem;
  line-height: 1.72;
  color: var(--ink);
  margin-bottom: 1.5rem;
}

.body p {
  margin: 0 0 1rem;
  text-wrap: pretty;
}

.body p:last-child {
  margin-bottom: 0;
}

.body p:first-child::first-letter {
  float: left;
  font-family: var(--font-serif);
  font-size: 3.4em;
  line-height: 0.8;
  padding: 0.07em 0.1em 0 0;
  color: var(--green);
}

.practice {
  margin: 0;
  padding-top: 1rem;
  border-top: 1px solid var(--line);
  font-family: var(--font-sans);
  font-size: 0.94rem;
  line-height: 1.6;
  color: var(--ink-soft);
}

.practice-label {
  margin-right: 0.6rem;
  font-weight: 500;
  font-size: 0.72rem;
  letter-spacing: 0.2em;
  text-transform: uppercase;
  color: var(--brown);
}

/* ==========================================================================
   5. FINALUL (Outro)
   ========================================================================== */
.outro-inner {
  position: relative;
  z-index: 1;
  text-align: center;
  max-width: 40rem;
}

.seal {
  width: 5.5rem;
  height: 5.5rem;
  color: var(--frame);
  margin-bottom: 1.6rem;
}

.seal-ring {
  stroke-dasharray: 1;
  stroke-dashoffset: 1;
  transition: stroke-dashoffset 1.8s cubic-bezier(0.6, 0, 0.2, 1) 0.2s;
}

.seal-ring.thin {
  transition-delay: 0.5s;
}

.seal-text {
  opacity: 0;
  transition: opacity 1s ease 1.2s;
}

.outro-title {
  font-family: var(--font-serif);
  font-style: italic;
  font-weight: 500;
  font-size: clamp(2.4rem, 4.6vw, 3.8rem);
  line-height: 1.05;
  text-wrap: balance;
  color: var(--green);
  margin: 0 0 1.3rem;
}

.outro-sub {
  font-family: var(--font-sans);
  font-size: 1.08rem;
  line-height: 1.6;
  color: var(--ink-soft);
  margin: 0 0 2.2rem;
}

.outro-actions {
  display: flex;
  justify-content: center;
  flex-wrap: wrap;
  gap: 1rem;
}

.btn {
  display: inline-flex;
  align-items: center;
  height: 2.9rem;
  padding: 0 1.6rem;
  box-sizing: border-box;
  border-radius: 2px;
  font-family: var(--font-sans);
  font-size: 0.8rem;
  letter-spacing: 0.15em;
  text-transform: uppercase;
  text-decoration: none;
  cursor: pointer;
  transition: background-color 0.3s ease, color 0.3s ease;
}

.btn-solid {
  background: var(--btn-green);
  border: 1px solid var(--btn-green);
  color: #f1e8d6;
}

.btn-solid:hover {
  background: #1b2d1e;
}

.btn-ghost {
  background: transparent;
  border: 1px solid var(--frame);
  color: var(--ink-soft);
}

.btn-ghost:hover {
  background: var(--frame);
  color: var(--bg);
}

/* ==========================================================================
   6. INDICATORUL LATERAL
   ========================================================================== */
.rail {
  position: fixed;
  top: 50%;
  right: 1.6rem;
  z-index: 20;
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 0.2rem;
  transform: translateY(-50%);
  opacity: 0;
  pointer-events: none;
  transition: opacity 0.5s ease;
}

.rail.visible {
  opacity: 1;
  pointer-events: auto;
}

.rail-btn {
  display: flex;
  align-items: center;
  gap: 0.6rem;
  height: 1.25rem;
  padding: 0;
  background: none;
  border: 0;
  cursor: pointer;
}

.rail-no {
  font-family: var(--font-serif);
  font-style: italic;
  font-size: 0.8rem;
  color: var(--green);
  opacity: 0;
  transform: translateX(6px);
  transition: opacity 0.3s ease, transform 0.3s ease;
}

.rail-tick {
  width: 0.9rem;
  height: 1px;
  background: var(--brown);
  opacity: 0.6;
  transition: width 0.35s ease, background-color 0.35s ease, opacity 0.35s ease;
}

.rail-btn:hover .rail-no,
.rail-btn.on .rail-no {
  opacity: 1;
  transform: translateX(0);
}

.rail-btn:hover .rail-tick {
  opacity: 1;
  width: 1.6rem;
}

.rail-btn.on .rail-tick {
  width: 2rem;
  background: var(--green);
  opacity: 1;
}

/* ==========================================================================
   7. ANIMAȚIILE DE APARIȚIE
   ========================================================================== */
.rv {
  opacity: 0;
  transition: opacity 0.9s ease var(--d, 0s);
}

.copy .rule-label { --d: 0.2s; }
.copy .lead { --d: 0.75s; }
.copy .body { --d: 0.95s; }
.copy .practice { --d: 1.15s; }
.plate-caption { --d: 1.2s; }
.intro-sub { --d: 0.7s; }
.scroll-hint { --d: 1.6s; }
.outro-sub { --d: 0.9s; }
.outro-actions { --d: 1.1s; }

.wipe {
  clip-path: inset(-15% 100% -15% -3%);
  transition: clip-path 1.1s cubic-bezier(0.65, 0, 0.2, 1) 0.3s;
}

.intro-title .line-2 {
  transition-delay: 0.55s;
}

.is-in .rv {
  opacity: 1;
}

.is-in .wipe {
  clip-path: inset(-15% -3% -15% -3%);
}

.is-in .divider {
  transform: scaleX(1);
}

.is-in .seal-ring {
  stroke-dashoffset: 0;
}

.is-in .seal-text {
  opacity: 1;
}

@keyframes drip {
  0% { transform: translateY(-100%); }
  60%, 100% { transform: translateY(260%); }
}

/* ==========================================================================
   8. ACCESIBILITATE & REDUCED MOTION
   ========================================================================== */
.rail-btn:focus-visible,
.btn:focus-visible {
  outline: 2px solid var(--green);
  outline-offset: 3px;
}

@media (prefers-reduced-motion: reduce) {
  .rv,
  .wipe,
  .plate-frame,
  .plate-img,
  .plate::before,
  .plate::after,
  .divider,
  .seal-ring,
  .seal-text,
  .rail,
  .rail-no,
  .rail-tick {
    transition: none !important;
  }
  .scroll-line::after,
  .vintage-noise {
    animation: none;
  }
}

/* ==========================================================================
   9. RESPONSIVE
   ========================================================================== */
@media (max-height: 860px) and (min-width: 901px) {
  .rule-label { margin-bottom: 0.6rem; }
  .rule-title { font-size: clamp(2rem, 3vw + 0.5rem, 2.8rem); margin-bottom: 0.8rem; }
  .divider { margin-bottom: 1rem; }
  .lead { font-size: 1.1rem; margin-bottom: 1rem; }
  .body { font-size: 0.95rem; line-height: 1.62; margin-bottom: 1rem; }
  .body p { margin-bottom: 0.7rem; }
  .practice { font-size: 0.88rem; padding-top: 0.75rem; }
}

@media (max-height: 700px) and (min-width: 901px) {
  .rule-title { font-size: clamp(1.8rem, 2.6vw + 0.4rem, 2.4rem); }
  .lead { font-size: 1.02rem; }
  .body { font-size: 0.9rem; line-height: 1.55; }
  .practice { font-size: 0.84rem; }
}

@media (max-width: 900px) {
  .screen {
    min-height: auto;
    padding: 2.5rem 6%;
  }
  .layout,
  .flip .layout {
    flex-direction: column;
    gap: 2.4rem;
  }
  .plate-wrap {
    width: min(100%, 22rem);
  }
  .plate {
    height: auto;
    width: 100%;
  }
  .plate-caption {
    width: auto;
    min-width: 0;
    text-align: center;
  }
  .copy {
    max-width: 34rem;
  }
  .intro-layout {
    gap: 2.4rem;
  }
  .rail {
    display: none;
  }
}
</style>
