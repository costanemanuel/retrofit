<script setup>
import { ref, reactive, onMounted, onBeforeUnmount } from 'vue'
import { RouterLink ,useRoute} from 'vue-router'
const route = useRoute()

/* Pozele din folderul photos (calea ../../ iese din views și din src) */
import imgCanvas from '@/assets/images/rules/beigfit.jpg'
import imgFit from '@/assets/images/rules/thefitandproportions.jpg'
import imgTwoThirds from '@/assets/images/rules/23rule.jpg'
import imgTexture from '@/assets/images/rules/textures.jpg'
import imgEarth from '@/assets/images/rules/colors.jpg'
import imgThree from '@/assets/images/rules/3colors.jpg'
import imgLayers from '@/assets/images/rules/layering.jpg'
import imgLogos from '@/assets/images/rules/nologos.jpg'
import imgAccessories from '@/assets/images/rules/accesories.jpg'

/* ==========================================================================
   CONȚINUTUL: cele 9 reguli.
   ========================================================================== */
const rules = [
  {
    n: 1,
    numeral: 'I',
    kicker: 'Being fit and in shape',
    title: 'The Ultimate Canvas',
    lead: 'Tailoring is often misunderstood as the art of hiding imperfections, when in fact its highest purpose is to drape over a well-constructed frame.',
    body: [
      'The golden age of menswear relied on the natural geometry of the wearer. Without a developed back and a defined waist, clothes have no structure to fall on. A disciplined regimen built on progressive overload, with the emphasis on back density and shoulder width, creates the classic V-taper.',
      'When the shoulders are broad and the waist is lean, knitted polos and pleated high-waisted trousers sit exactly where they were designed to. True sartorial elegance is not just worn; it is earned.',
    ],
    practice: 'Train the back and shoulders, keep the waist lean. Every garment you own will improve.',
    img: imgCanvas,
    alt: 'Man in an olive ribbed knit polo and pleated beige trousers on a sunlit terrace',
    ar: '736 / 920',
    caption: 'Olive ribbed knit, pleated sand trousers.',
  },
  {
    n: 2,
    numeral: 'II',
    kicker: 'The fit and proportions',
    title: 'The Fit & Proportions',
    lead: 'A $5000 bespoke suit will look cheap if it doesn’t fit properly, while a $200 thrifted jacket can look like luxury if tailored to perfection.',
    body: [
      'Every sartorial aesthetic begins with proportion: the alignment of the shoulder seam, the drape across the chest, the break of the trousers. No expensive fabric can compensate for a garment that ignores the geometry of your body.',
      'Understanding your own geometry is the difference between wearing a garment and letting the garment wear you. Precision in tailoring makes every line complement your natural structure.',
    ],
    practice: 'Check three points first: the shoulder seam, the sleeve length and the trouser break. A good tailor fixes the rest.',
    img: imgFit,
    alt: 'Man in a light blue shirt and high-rise beige trousers in front of a wardrobe mirror',
    ar: '735 / 1105',
    caption: 'Light blue shirt, high-rise pleated trousers.',
  },
  {
    n: 3,
    numeral: 'III',
    kicker: 'The rule of 2/3',
    title: 'The Rule of Two-Thirds',
    lead: 'Where the eye divides the body decides how tall the man looks.',
    body: [
      'Cut the body in two, visually. High-waisted trousers should claim two thirds of the figure and leave the top, whether a tee, a knit or a shirt, the remaining third. The longer line of the leg stretches the whole silhouette.',
      'Low-slung trousers do the opposite: they push the waistline down, shorten the legs and stretch the torso. Raise the waist to its natural place and the proportions correct themselves.',
    ],
    practice: 'Trousers rise to the natural waist; the top ends at the belt. One third above, two thirds below.',
    img: imgTwoThirds,
    alt: 'Diagram of the 1/3 to 2/3 rule showing a man in a white tee and grey pleated trousers',
    ar: '735 / 919',
    caption: 'The 1/3 – 2/3 rule, diagrammed.',
  },
  {
    n: 4,
    numeral: 'IV',
    kicker: 'Material and texture',
    title: 'Fabric & Texture',
    lead: 'Cloth decides how a garment falls, and texture gives an outfit its depth.',
    body: [
      'A good fabric moves with the body and holds its line. It has weight, drape and a surface that catches the light unevenly and quietly. Wool, flannel, tweed, linen, suede and heavy cotton do this; thin synthetics rarely do.',
      'In a restrained palette, texture does the work that color would otherwise do. A cable knit beside smooth flannel, suede beside leather: contrast you can feel before you see it.',
    ],
    practice: 'Judge cloth with your hands first: its weight, its grain, and how it recovers after you crease it.',
    img: imgTexture,
    alt: 'The Heritage Archive: a grid of cable, ribbed and argyle knitwear',
    ar: '736 / 1104',
    caption: 'The Heritage Archive: cable, rib and argyle knits.',
  },
  {
    n: 5,
    numeral: 'V',
    kicker: 'Neutral and earthy tones',
    title: 'The Earth Palette',
    lead: 'Neutral tones are the quietest form of confidence, and the most versatile.',
    body: [
      'Cream, camel, navy, olive, charcoal, forest green, burgundy and taupe: shades drawn from earth, stone and old leather. They combine without effort and they never date, which is why every lasting wardrobe is built on them.',
      'Within these tones, choose by undertone. Warm skin tends to suit camel, olive and cream; cooler skin carries navy, charcoal and burgundy. The right shade looks as if it belongs to you.',
    ],
    practice: 'Start from one neutral base, navy, olive or camel, before you add anything else.',
    img: imgEarth,
    alt: 'The Old Money color palette: cream, camel, navy, olive, charcoal, forest green, burgundy and taupe',
    ar: '736 / 1104',
    caption: 'The Old Money palette, eight timeless tones.',
  },
  {
    n: 6,
    numeral: 'VI',
    kicker: 'Max 3 colors',
    title: 'Three Colors, No More',
    lead: 'Restraint is what makes an outfit look composed rather than assembled.',
    body: [
      'Limit every outfit to three colors. Past three, the eye stops reading a look and starts counting pieces. A short palette keeps the whole figure cohesive and lets the cut and the cloth speak.',
      'Tonal dressing makes it easy: ivory, cream and stone, or olive, tan and brown, sit together because they share a temperature. The result looks calm, deliberate and expensive.',
    ],
    practice: 'Choose a main color, a supporting one and an accent. If a fourth appears, take it off.',
    img: imgThree,
    alt: 'Man in a white polo, cream knit over the shoulders and cream trousers beside a stone balustrade',
    ar: '735 / 1105',
    caption: 'White, cream and one dark accent.',
  },
  {
    n: 7,
    numeral: 'VII',
    kicker: 'Layering',
    title: 'The Art of Layering',
    lead: 'Layers add dimension: a collar here, a knit there, a jacket to hold it all together.',
    body: [
      'A cable knit over an Oxford shirt, a jacket over the knit. Each layer shows a little of the one beneath it, a collar edge, a cuff, a different texture. That small reveal gives a depth no single piece can.',
      'Order matters as much as choice. Go from fine to heavy and from smooth to coarse, and keep every layer slim enough to sit under the next. Layering should add dimension, not bulk.',
    ],
    practice: 'Let the collar and cuff of the base layer show, and change texture, not only color, between layers.',
    img: imgLayers,
    alt: 'Flat lay of a moss green cable knit over a white Oxford collar with cream chinos and suede loafers',
    ar: '736 / 1104',
    caption: 'Cable knit over an Oxford collar.',
  },
  {
    n: 8,
    numeral: 'VIII',
    kicker: 'No logos, no graphic tees',
    title: 'No Logos, No Prints',
    lead: 'Authentic luxury is discreet. Refusing to be a billboard is a sign of refinement.',
    body: [
      'Logos and graphic prints turn a man into advertising, and they date a look faster than anything else. Quality speaks through cut, cloth and finish, to those who know how to read it.',
      'A plain linen shirt, pleated trousers and suede loafers say more than any monogram. People remember how an outfit looked on you, not whose name was stitched on it.',
    ],
    practice: 'Choose plain surfaces and solid colors. If a label can be read from across the room, leave it in the shop.',
    img: imgLogos,
    alt: 'Flat lay of a cream linen shirt, pleated brown trousers, suede loafers, a leather belt and a watch',
    ar: '736 / 1104',
    caption: 'Linen shirt, suede loafers, not a logo in sight.',
  },
  {
    n: 9,
    numeral: 'IX',
    kicker: 'Accessories',
    title: 'The Final Touch',
    lead: 'Accessories are the last stroke, never the foundation.',
    body: [
      'A fine watch, a leather belt, good loafers or a silk pocket square complete a look that is already solid. Worn over a weak base, they only draw attention to what is missing.',
      'Keep them few, simple and well made. Match your leathers, let your metals agree, and let one piece lead while the others support. The best accessory is noticed only on a second look.',
    ],
    practice: 'Match belt and shoes, choose one metal, and stop at two or three pieces.',
    img: imgAccessories,
    alt: 'Moodboard of a man in a suede jacket with a watch, leather bag, loafers, coffee and books',
    ar: '736 / 1104',
    caption: 'A watch, leather, suede and dark wood.',
  },
]

/* ==========================================================================
   LOGICA & INTERSECTION OBSERVER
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

  // 1. Poziționăm instantaneu containerul la #hash ÎNAINTE de primul cadru (fără setTimeout și fără scroll animat peste pagină)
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

  // 2. Observer-ele pornesc doar pentru restul secțiunilor (nu și pentru initialTarget)
  if (reduceMotion || !hasObserver) {
    screens.forEach((el) => {
      shown[el.dataset.key] = true
    })
  } else {
    revealObserver = new IntersectionObserver(
      (entries) => {
        for (const entry of entries) {
          if (!entry.isIntersecting) continue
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

    // 3. Ridicăm cortina pe secțiunea țintă abia după ce imaginea e încărcată (identic cu TipsView)
    if (initialTarget) {
      const key = initialTarget.dataset.key
      const targetImg = initialTarget.querySelector('img')

      const startReveal = () => {
        requestAnimationFrame(() => {
          requestAnimationFrame(() => {
            shown[key] = true
          })
        })
      }

      if (targetImg && !targetImg.complete) {
        targetImg.addEventListener('load', startReveal, { once: true })
        targetImg.addEventListener('error', startReveal, { once: true })
      } else {
        startReveal()
      }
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
})
</script>

<template>
  <div ref="rootEl" class="rules-page">

    <!-- EFECTUL DE FILM GRANULAT (VINTAGE NOISE) -->
    <div class="vintage-noise" aria-hidden="true"></div>

    <!-- INDICATOR LATERAL -->
    <nav class="rail" :class="{ visible: active >= 0 && active < rules.length }" aria-label="Jump to a rule">
      <button
        v-for="(r, i) in rules"
        :key="r.n"
        type="button"
        class="rail-btn"
        :class="{ on: active === i }"
        :aria-label="`Rule ${r.numeral}: ${r.title}`"
        :aria-current="active === i ? 'true' : undefined"
        @click="go(`#rule-${r.n}`)"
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
            <span class="wipe line-1">The Rules</span>
            <span class="wipe line-2">of Fashion.</span>
          </h1>
          <p class="intro-sub rv">
            Nine principles for dressing well, in the order that builds a wardrobe: the body first, the details last.
          </p>
          <p class="scroll-hint rv">
            <span class="scroll-line"></span>
            Scroll, or pick a rule from the contents
          </p>
        </div>

        <nav class="contents rv" aria-label="Contents">
          <p class="contents-head">Contents</p>
          <ol class="toc">
            <li
              v-for="(r, i) in rules"
              :key="r.n"
              class="toc-item"
              :style="{ '--d': `${0.8 + i * 0.07}s` }"
            >
              <button type="button" class="toc-row" @click="go(`#rule-${r.n}`)">
                <span class="toc-no">{{ r.numeral }}</span>
                <span class="toc-title">{{ r.title }}</span>
                <span class="toc-leader"></span>
                <span class="toc-kicker">{{ r.kicker }}</span>
              </button>
            </li>
          </ol>
        </nav>
      </div>
    </header>

    <!-- CELE 9 REGULI -->
    <section
      v-for="(r, i) in rules"
      :id="`rule-${r.n}`"
      :key="r.n"
      class="screen rule"
      :class="{ flip: i % 2 === 1, 'is-in': shown[r.n] }"
      :data-key="r.n"
      :data-spy="i"
      :aria-labelledby="`rule-${r.n}-title`"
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
                :loading="route.hash === `#rule-${r.n}` ? 'eager' : 'lazy'"
                decoding="async"
              />
            </div>
          </div>
          <figcaption class="plate-caption rv">
            <span class="cap-no">Plate {{ r.numeral }}.</span> {{ r.caption }}
          </figcaption>
        </figure>

        <div class="copy">
          <p class="rule-label rv">
            <span class="rule-no">Rule {{ r.n }}</span>
            <span class="rule-line"></span>
            <span class="rule-kicker">{{ r.kicker }}</span>
          </p>
          <h2 :id="`rule-${r.n}-title`" class="rule-title wipe">{{ r.title }}.</h2>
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
    <footer class="screen outro" :class="{ 'is-in': shown.outro }" data-key="outro" :data-spy="rules.length">
      <div class="outro-inner">
        <svg class="seal" viewBox="0 0 96 96" aria-hidden="true">
          <circle class="seal-ring" cx="48" cy="48" r="44" pathLength="1" fill="none" stroke="currentColor" stroke-width="1" />
          <circle class="seal-ring thin" cx="48" cy="48" r="39" pathLength="1" fill="none" stroke="currentColor" stroke-width=".5" />
          <text class="seal-text" x="48" y="57" text-anchor="middle" font-family="'Playfair Display', Georgia, serif" font-size="26" fill="currentColor">RF</text>
        </svg>
        <h2 class="outro-title wipe">Dressing well is a skill.</h2>
        <p class="outro-sub rv">Learn the rules first. Your own style will grow out of them.</p>
        <div class="outro-actions rv">
          <RouterLink to="/tips" class="btn btn-solid">Read the tips &rarr;</RouterLink>
          <RouterLink to="/" class="btn btn-ghost">&larr; Back to catalog</RouterLink>
        </div>
      </div>
    </footer>
  </div>
</template>

<style scoped>
/* ==========================================================================
   NOISE (VINTAGE FILM GRAIN) - Efect premium invizibil la click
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
   2. INTRODUCERE + CUPRINS
   ========================================================================== */
.intro-layout {
  width: 100%;
  max-width: 72rem;
  display: grid;
  grid-template-columns: minmax(0, 1fr) minmax(0, 31rem);
  gap: clamp(2rem, 6vw, 5rem);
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
  max-width: 26rem;
  margin: 0 0 2.4rem;
}

.scroll-hint {
  display: flex;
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
  height: 2.6rem;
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

.contents {
  position: relative;
  box-sizing: border-box;
  padding: 1.8rem 2.2rem 1.5rem;
  border: 1px solid var(--frame);
  background: rgba(255, 250, 240, 0.28);
}

.contents::before {
  content: '';
  position: absolute;
  inset: 6px;
  border: 1px solid var(--line);
  pointer-events: none;
}

.contents-head {
  margin: 0 0 0.7rem;
  text-align: center;
  font-family: var(--font-serif);
  font-style: italic;
  font-size: 1.15rem;
  color: var(--brown);
}

.toc {
  list-style: none;
  margin: 0;
  padding: 0;
}

.toc-row {
  width: 100%;
  display: flex;
  align-items: baseline;
  gap: 0.8rem;
  padding: 0.5rem 0;
  background: none;
  border: 0;
  cursor: pointer;
  text-align: left;
  font: inherit;
  color: inherit;
}

.toc-no {
  flex: 0 0 2.3rem;
  font-family: var(--font-serif);
  font-style: italic;
  font-size: 0.95rem;
  color: var(--brown);
}

.toc-title {
  font-family: var(--font-serif);
  font-size: 1.08rem;
  color: var(--ink);
  white-space: nowrap;
  transition: color 0.3s ease;
}

.toc-leader {
  flex: 1;
  min-width: 1rem;
  height: 0;
  border-bottom: 1px dotted var(--line);
  transition: border-color 0.3s ease;
}

.toc-kicker {
  font-family: var(--font-sans);
  font-style: italic;
  font-size: 0.78rem;
  color: var(--ink-soft);
  white-space: nowrap;
}

.toc-row:hover .toc-title {
  color: var(--brown);
}

.toc-row:hover .toc-leader {
  border-color: var(--brown);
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
  filter: contrast(1.04) sepia(0.06) saturate(0.96);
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
.contents { --d: 0.5s; }
.outro-sub { --d: 0.9s; }
.outro-actions { --d: 1.1s; }

.wipe {
  clip-path: inset(-15% 100% -15% -3%);
  transition: clip-path 1.1s cubic-bezier(0.65, 0, 0.2, 1) 0.3s;
}

.intro-title .line-2 {
  transition-delay: 0.55s;
}

.toc-item {
  opacity: 0;
  transition: opacity 0.7s ease var(--d, 0s);
}

.is-in .rv,
.is-in .toc-item {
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
.toc-row:focus-visible,
.rail-btn:focus-visible,
.btn:focus-visible {
  outline: 2px solid var(--green);
  outline-offset: 3px;
}

@media (prefers-reduced-motion: reduce) {
  .rv,
  .toc-item,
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
  .toc-row { padding: 0.38rem 0; }
}

@media (max-height: 700px) and (min-width: 901px) {
  .rule-title { font-size: clamp(1.8rem, 2.6vw + 0.4rem, 2.4rem); }
  .lead { font-size: 1.02rem; }
  .body { font-size: 0.9rem; line-height: 1.55; }
  .practice { font-size: 0.84rem; }
  .toc-row { padding: 0.28rem 0; }
}

@media (max-width: 1200px) {
  .toc-kicker { display: none; }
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
    grid-template-columns: minmax(0, 1fr);
    gap: 2.4rem;
  }
  .rail {
    display: none;
  }
}
</style>
