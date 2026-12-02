<script setup>
import { RouterLink } from 'vue-router'

/* Importurile tale originale pentru pozele statice */
import mainHeroImg from '@/assets/images/catalog/main.webp'
import theFitImg from '@/assets/images/catalog/thefit.webp'
import thePaletteImg from '@/assets/images/catalog/thepalette.webp'
import theDetailsImg from '@/assets/images/catalog/thedetails.webp'

// Cele 3 piloni sartoriali cu rutele și ancorele (#hash) exacte către secțiunile cerute
const pillars = [
  {
    id: 1,
    name: 'THE FIT',
    imageUrl: theFitImg,
    route: { path: '/rules', hash: '#rule-1' } // -> Rule 1: Being fit and in shape
  },
  {
    id: 2,
    name: 'THE PALETTE',
    imageUrl: thePaletteImg,
    route: { path: '/color', hash: '#tip-1' } // -> Part 1 (ecranul 2): The Colour Wheel
  },
  {
    id: 3,
    name: 'THE DETAILS',
    imageUrl: theDetailsImg,
    route: { path: '/rules', hash: '#rule-9' } // -> Rule 9: Accessories
  }
]

</script>

<template>
  <div class="catalog-page">

    <!-- SECȚIUNEA HERO: Imaginea mare și textul descriptiv -->
    <div class="hero-split">
      <div class="hero-text-box">
        <div class="inner-wrapper">
          <div class="eyebrow">
            <span class="text">THE ART OF DRESSING WELL &bull; EST. 1974</span>
          </div>
          <h1 class="main-title">Elegance is never<br>accidental.</h1>
          <p class="main-desc">
            True style ignores fleeting trends.<br>
            Master the art of enduring proportions<br>
            and effortless combinations.
          </p>
          <div class="hero-actions">
            <!-- Text static, pur estetic, fără butoane -->
            <span class="hero-static-subtitle">THE GENTLEMAN'S WARDROBE &bull; PREMIUM TAILORING</span>
          </div>
        </div>
      </div>
      <div class="hero-image-box">
        <img :src="mainHeroImg" alt="Vintage Style Hero" class="hero-image">
      </div>
    </div>

    <!-- SECȚIUNEA PILONI: THE FIT, THE PALETTE, THE DETAILS -->
    <section class="pillars-section">

      <div class="section-divider">
        <div class="divider-line"></div>
        <span class="divider-title">THE WELL-DRESSED MAN</span>
        <div class="divider-line"></div>
      </div>

      <div class="pillars-grid">
        <RouterLink
          v-for="pillar in pillars"
          :key="pillar.id"
          :to="pillar.route"
          class="pillar-card custom-link"
        >
          <div class="img-wrapper hover-zoom">
            <img :src="pillar.imageUrl" :alt="pillar.name">
          </div>
          <h3 class="pillar-title">{{ pillar.name }}</h3>
        </RouterLink>
      </div>

      <!-- BANNER AI STYLIST -->
      <div class="style-advisor-banner">
        <div class="advisor-left">
          <svg class="advisor-laurel" viewBox="0 0 28 30" aria-hidden="true" fill="currentColor">
            <path d="M12.44 26.69 A11.2 11.2 0 0 1 8.40 5.90" fill="none" stroke="currentColor" stroke-width=".55"/>
            <ellipse cx="1.35" cy="0" rx="1.5" ry=".62" transform="translate(11.29 26.47) rotate(-204.0)"/>
            <ellipse cx="1.35" cy="0" rx="1.5" ry=".62" transform="translate(11.29 26.47) rotate(-128.0)"/>
            <ellipse cx="1.35" cy="0" rx="1.5" ry=".62" transform="translate(8.92 25.58) rotate(-191.0)"/>
            <ellipse cx="1.35" cy="0" rx="1.5" ry=".62" transform="translate(8.92 25.58) rotate(-115.0)"/>
            <ellipse cx="1.35" cy="0" rx="1.5" ry=".62" transform="translate(6.80 24.18) rotate(-178.0)"/>
            <ellipse cx="1.35" cy="0" rx="1.5" ry=".62" transform="translate(6.80 24.18) rotate(-102.0)"/>
            <ellipse cx="1.35" cy="0" rx="1.5" ry=".62" transform="translate(5.06 22.34) rotate(-165.0)"/>
            <ellipse cx="1.35" cy="0" rx="1.5" ry=".62" transform="translate(5.06 22.34) rotate(-89.0)"/>
            <ellipse cx="1.35" cy="0" rx="1.5" ry=".62" transform="translate(3.77 20.16) rotate(-152.0)"/>
            <ellipse cx="1.35" cy="0" rx="1.5" ry=".62" transform="translate(3.77 20.16) rotate(-76.0)"/>
            <ellipse cx="1.35" cy="0" rx="1.5" ry=".62" transform="translate(3.01 17.74) rotate(-139.0)"/>
            <ellipse cx="1.35" cy="0" rx="1.5" ry=".62" transform="translate(3.01 17.74) rotate(-63.0)"/>
            <ellipse cx="1.35" cy="0" rx="1.5" ry=".62" transform="translate(2.81 15.21) rotate(-126.0)"/>
            <ellipse cx="1.35" cy="0" rx="1.5" ry=".62" transform="translate(2.81 15.21) rotate(-50.0)"/>
            <ellipse cx="1.35" cy="0" rx="1.5" ry=".62" transform="translate(3.18 12.70) rotate(-113.0)"/>
            <ellipse cx="1.35" cy="0" rx="1.5" ry=".62" transform="translate(3.18 12.70) rotate(-37.0)"/>
            <ellipse cx="1.35" cy="0" rx="1.5" ry=".62" transform="translate(4.11 10.34) rotate(-100.0)"/>
            <ellipse cx="1.35" cy="0" rx="1.5" ry=".62" transform="translate(4.11 10.34) rotate(-24.0)"/>
            <ellipse cx="1.35" cy="0" rx="1.5" ry=".62" transform="translate(5.55 8.25) rotate(-87.0)"/>
            <ellipse cx="1.35" cy="0" rx="1.5" ry=".62" transform="translate(5.55 8.25) rotate(-11.0)"/>
            <ellipse cx="1.35" cy="0" rx="1.5" ry=".62" transform="translate(7.42 6.54) rotate(-74.0)"/>
            <ellipse cx="1.35" cy="0" rx="1.5" ry=".62" transform="translate(7.42 6.54) rotate(2.0)"/>
            <path d="M15.56 26.69 A11.2 11.2 0 0 0 19.60 5.90" fill="none" stroke="currentColor" stroke-width=".55"/>
            <ellipse cx="1.35" cy="0" rx="1.5" ry=".62" transform="translate(16.71 26.47) rotate(-52.0)"/>
            <ellipse cx="1.35" cy="0" rx="1.5" ry=".62" transform="translate(16.71 26.47) rotate(24.0)"/>
            <ellipse cx="1.35" cy="0" rx="1.5" ry=".62" transform="translate(19.08 25.58) rotate(-65.0)"/>
            <ellipse cx="1.35" cy="0" rx="1.5" ry=".62" transform="translate(19.08 25.58) rotate(11.0)"/>
            <ellipse cx="1.35" cy="0" rx="1.5" ry=".62" transform="translate(21.20 24.18) rotate(-78.0)"/>
            <ellipse cx="1.35" cy="0" rx="1.5" ry=".62" transform="translate(21.20 24.18) rotate(-2.0)"/>
            <ellipse cx="1.35" cy="0" rx="1.5" ry=".62" transform="translate(22.94 22.34) rotate(-91.0)"/>
            <ellipse cx="1.35" cy="0" rx="1.5" ry=".62" transform="translate(22.94 22.34) rotate(-15.0)"/>
            <ellipse cx="1.35" cy="0" rx="1.5" ry=".62" transform="translate(24.23 20.16) rotate(-104.0)"/>
            <ellipse cx="1.35" cy="0" rx="1.5" ry=".62" transform="translate(24.23 20.16) rotate(-28.0)"/>
            <ellipse cx="1.35" cy="0" rx="1.5" ry=".62" transform="translate(24.99 17.74) rotate(-117.0)"/>
            <ellipse cx="1.35" cy="0" rx="1.5" ry=".62" transform="translate(24.99 17.74) rotate(-41.0)"/>
            <ellipse cx="1.35" cy="0" rx="1.5" ry=".62" transform="translate(25.19 15.21) rotate(-130.0)"/>
            <ellipse cx="1.35" cy="0" rx="1.5" ry=".62" transform="translate(25.19 15.21) rotate(-54.0)"/>
            <ellipse cx="1.35" cy="0" rx="1.5" ry=".62" transform="translate(24.82 12.70) rotate(-143.0)"/>
            <ellipse cx="1.35" cy="0" rx="1.5" ry=".62" transform="translate(24.82 12.70) rotate(-67.0)"/>
            <ellipse cx="1.35" cy="0" rx="1.5" ry=".62" transform="translate(23.89 10.34) rotate(-156.0)"/>
            <ellipse cx="1.35" cy="0" rx="1.5" ry=".62" transform="translate(23.89 10.34) rotate(-80.0)"/>
            <ellipse cx="1.35" cy="0" rx="1.5" ry=".62" transform="translate(22.45 8.25) rotate(-169.0)"/>
            <ellipse cx="1.35" cy="0" rx="1.5" ry=".62" transform="translate(22.45 8.25) rotate(-93.0)"/>
            <ellipse cx="1.35" cy="0" rx="1.5" ry=".62" transform="translate(20.58 6.54) rotate(-182.0)"/>
            <ellipse cx="1.35" cy="0" rx="1.5" ry=".62" transform="translate(20.58 6.54) rotate(-106.0)"/>
            <text x="14" y="18.6" text-anchor="middle" font-family="'Playfair Display', Georgia, serif" font-size="9.2" letter-spacing=".2" fill="currentColor">RF</text>
          </svg>
          <span class="advisor-title">YOUR PRIVATE STYLE ADVISOR</span>
        </div>
        <div class="advisor-center">
          <p>Get personalized style guidance, curated looks and timeless recommendations from our AI stylist.</p>
        </div>
        <div class="advisor-right">
          <RouterLink to="/ai-stylist" class="btn-stylist custom-btn-link">
            AI STYLIST &rarr;
          </RouterLink>
        </div>
      </div>
    </section>
  </div>
</template>

<style scoped>
.catalog-page {
  display: flex;
  flex-direction: column;
  height: 100%;
}

.hero-split {
  display: flex;
  height: calc(var(--u) * 21.5);
  flex-shrink: 0;
}

.hero-text-box {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  justify-content: flex-start;
  padding: 0 0 0 3.2%;
}

.inner-wrapper {
  width: max-content;
  display: flex;
  flex-direction: column;
  margin-top: calc(var(--u) * 2.8);
}

.eyebrow {
  display: flex;
  align-items: center;
  margin-bottom: calc(var(--u) * 0.5);
}

.eyebrow .text {
  font-family: var(--font-sans);
  font-size: calc(var(--u) * 1.25);
  line-height: 1;
  letter-spacing: 0.07em;
  color: var(--ink);
}

.main-title {
  font-family: var(--font-serif);
  font-size: calc(var(--u) * 4.6);
  font-style: italic;
  font-weight: 500;
  line-height: 0.95;
  letter-spacing: 0.05em;
  word-spacing: 0.3em;
  color: var(--green);
  margin: 0 0 calc(var(--u) * 0.9) 0;
}

.main-desc {
  font-family: var(--font-sans);
  font-size: calc(var(--u) * 1.2);
  line-height: 1.3;
  color: var(--ink);
  margin: 0 0 calc(var(--u) * 0.9) 0;
}

.hero-actions {
  display: flex;
  align-items: center;
  margin-top: calc(var(--u) * 0.5);
}

.hero-static-subtitle {
  font-family: var(--font-sans);
  font-size: calc(var(--u) * 0.95);
  letter-spacing: 0.18em;
  color: var(--brown);
  text-transform: uppercase;
  font-weight: 500;
}

.hero-image-box {
  flex: 0 0 47.1%;
  margin-right: 2.35%;
  height: 100%;
  position: relative;
}

.hero-image {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  object-fit: cover;
  object-position: center 15%;
  display: block;
  box-shadow: 0 0 0 1px rgba(255, 250, 240, 0.35);
}

.pillars-section {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
}

.section-divider {
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  margin: calc(var(--u) * 2.2) 2.83% calc(var(--u) * 0.8);
}

.divider-line {
  flex: 1;
  height: 1px;
  background-color: var(--line);
}

.divider-title {
  font-family: var(--font-sans);
  font-size: calc(var(--u) * 1.15);
  line-height: 1;
  letter-spacing: 0.125em;
  color: var(--ink);
  padding: 0 1.1%;
  white-space: nowrap;
}

.pillars-grid {
  display: flex;
  gap: 1.2%;
  flex: 1;
  min-height: 0;
  margin: 0 2.83%;
}

.pillar-card {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  text-align: center;
  height: 100%;
}

.img-wrapper {
  width: 100%;
  flex: 1;
  min-height: 0;
}

.img-wrapper img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  object-position: center 25%;
  display: block;
}

.pillar-title {
  font-family: var(--font-sans);
  font-size: calc(var(--u) * 1.15);
  font-weight: 400;
  line-height: 1.2;
  letter-spacing: 0.02em;
  color: var(--ink);
  margin: calc(var(--u) * 0.4) 0 0;
}

.style-advisor-banner {
  display: grid;
  grid-template-columns: 32.3% auto 1fr;
  align-items: center;
  flex-shrink: 0;
  box-sizing: border-box;
  height: calc(var(--u) * 3.2);
  margin: calc(var(--u) * 1.5) 1.55% calc(var(--u) * 1.1);
  padding: 0 calc(var(--u) * 1) 0 calc(var(--u) * 1.2);
  border: 1px solid var(--frame);
  border-radius: calc(var(--u) * 0.1);
}

.advisor-left {
  display: flex;
  align-items: center;
  gap: calc(var(--u) * 0.7);
  min-width: 0;
}

.advisor-laurel {
  flex-shrink: 0;
  width: calc(var(--u) * 2.3);
  height: calc(var(--u) * 2.5);
  color: #3F3828;
}

.advisor-title {
  font-family: var(--font-sans);
  font-size: calc(var(--u) * 0.85);
  line-height: 1;
  letter-spacing: 0.02em;
  color: var(--ink);
  white-space: nowrap;
}

.advisor-center {
  text-align: center;
}

.advisor-center p {
  font-family: var(--font-sans);
  font-style: italic;
  font-size: calc(var(--u) * 0.78);
  line-height: 1.2;
  color: var(--ink);
  margin: 0;
  white-space: nowrap;
}

.advisor-right {
  display: flex;
  justify-content: flex-end;
}

.btn-stylist {
  background: transparent;
  border: 1px solid var(--frame);
  border-radius: 999px;
  height: calc(var(--u) * 2.0);
  padding: 0 calc(var(--u) * 0.85);
  font-family: var(--font-sans);
  font-size: calc(var(--u) * 0.8);
  letter-spacing: 0.03em;
  color: var(--ink-soft);
  cursor: pointer;
  white-space: nowrap;
  transition: background 0.3s, color 0.3s;
}

.btn-stylist:hover {
  background: rgba(69, 58, 38, 0.08);
  color: var(--ink);
}

.custom-link {
  text-decoration: none;
  color: inherit;
  cursor: pointer;
}

.custom-btn-link {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  text-decoration: none;
}

.hover-zoom {
  overflow: hidden;
}

.hover-zoom img {
  transition: transform 0.8s cubic-bezier(0.25, 0.46, 0.45, 0.94);
}

.pillar-card:hover .hover-zoom img {
  transform: scale(1.05);
}

.pillar-card:hover .pillar-title {
  color: var(--brown);
  transition: color 0.3s ease;
}
</style>

<!-- ==========================================================================
     TELEFON (până la 768px): totul se așază pe o coloană, pozele devin carduri.
     Pe PC nu se schimbă nimic.
     ========================================================================== -->
<style scoped>
@media (max-width: 768px) {
  .catalog-page {
    height: auto;
  }

  /* Poza mare deasupra, textul dedesubt */
  .hero-split {
    flex-direction: column-reverse;
    height: auto;
  }

  .hero-image-box {
    flex: none;
    height: 62vw;
    margin: 14px 16px 0;
    border-radius: 22px;
    overflow: hidden;
    box-shadow: 0 18px 40px -18px rgba(45, 30, 12, 0.55);
  }

  .hero-text-box {
    padding: 22px 20px 0;
  }

  .inner-wrapper {
    width: auto;
    margin-top: 0;
  }

  .eyebrow .text {
    font-size: 10.5px;
    letter-spacing: 0.2em;
    color: var(--brown);
  }

  .main-title {
    font-size: 42px;
    line-height: 1.02;
    letter-spacing: 0.01em;
    word-spacing: 0.08em;
    margin: 6px 0 12px;
  }

  .main-desc {
    font-size: 15px;
    line-height: 1.55;
  }

  .main-desc br {
    display: none;
  }

  .hero-static-subtitle {
    font-size: 9.5px;
    letter-spacing: 0.18em;
  }

  .section-divider {
    margin: 30px 20px 16px;
  }

  .divider-title {
    font-size: 10.5px;
    letter-spacing: 0.2em;
    padding: 0 12px;
  }

  /* Cei trei piloni: carduri unul sub altul */
  .pillars-grid {
    flex-direction: column;
    gap: 22px;
    margin: 0 16px;
  }

  .pillar-card {
    height: auto;
  }

  .img-wrapper {
    flex: none;
    aspect-ratio: 4 / 3;
    border-radius: 22px;
    overflow: hidden;
    box-shadow: 0 18px 40px -20px rgba(45, 30, 12, 0.55);
  }

  .pillar-title {
    font-size: 11.5px;
    letter-spacing: 0.22em;
    margin-top: 12px;
  }

  /* Bannerul AI devine un card verde lucios */
  .style-advisor-banner {
    grid-template-columns: 1fr;
    gap: 12px;
    height: auto;
    margin: 30px 16px 26px;
    padding: 24px 22px;
    border: 0;
    border-radius: 24px;
    text-align: center;
    background: linear-gradient(160deg, #2c4a33 0%, #1b2d1e 60%, #132119 100%);
    box-shadow: 0 22px 44px -20px rgba(20, 35, 25, 0.75), inset 0 1px 0 rgba(255, 255, 255, 0.12);
  }

  .advisor-left {
    justify-content: center;
  }

  .advisor-laurel,
  .advisor-title {
    color: #e5c99b;
  }

  .advisor-laurel {
    width: 28px;
    height: 30px;
  }

  .advisor-title {
    font-size: 11px;
    letter-spacing: 0.18em;
  }

  .advisor-center p {
    white-space: normal;
    font-size: 15px;
    line-height: 1.5;
    color: rgba(244, 238, 228, 0.82);
  }

  .advisor-right {
    justify-content: center;
  }

  .btn-stylist {
    height: 46px;
    padding: 0 26px;
    border: 0;
    background: #e5c99b;
    color: #1b2d1e;
    font-size: 12px;
    letter-spacing: 0.16em;
  }
}
</style>
