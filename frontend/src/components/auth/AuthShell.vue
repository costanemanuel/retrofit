<script setup>
// Sign in / Register în stilul paginii AI Stylist:
// o poză pe tot ecranul, panoul de sticlă în mijloc, text doar dedesubt.
import { RouterLink } from 'vue-router'
import bgImg from '@/assets/images/auth/sign.jpg'
import '@/assets/styles/forms.css'

defineProps({
  eyebrow: { type: String, default: '' },
  title: { type: String, required: true },
  subtitle: { type: String, default: '' }
})
</script>

<template>
  <div class="auth-page">
    <img class="bg" :src="bgImg" alt="" aria-hidden="true" />
    <div class="grain" aria-hidden="true"></div>

    <section class="auth-card">
      <span v-if="eyebrow" class="auth-eyebrow">{{ eyebrow }}</span>
      <h1 class="auth-title">{{ title }}</h1>
      <p v-if="subtitle" class="auth-subtitle">{{ subtitle }}</p>
      <slot />
    </section>

    <footer class="below">
      <span>THE ART OF DRESSING WELL · EST. 1974</span>
      <RouterLink to="/rules" class="below-link">READ THE RULES →</RouterLink>
    </footer>
  </div>
</template>

<style scoped>
.auth-page {
  position: relative;
  min-height: 100%;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: flex-start;
  gap: 1.1rem;
  box-sizing: border-box;
  padding: 1rem 1.25rem 2.5rem;
  background: #e7dac5;
  overflow: hidden;
  isolation: isolate;
}

/* Dacă meniul e transparent peste poză, lăsăm loc pentru el */
:global(.immersive) .auth-page {
  padding-top: calc(var(--nav-h, 60px) + 1rem);
}

.bg {
  /* fixed: poza ține mereu cât ecranul, oricât de lung e formularul (altfel se mărește și taie personajele) */
  position: fixed;
  inset: 0;
  z-index: -2;
  width: 100%;
  height: 100%;
  object-fit: cover;
  object-position: center 25%;
  filter: brightness(0.92) contrast(1.05);
}

.grain {
  position: fixed;
  inset: 0;
  z-index: -1;
  pointer-events: none;
  opacity: 0.04;
  background-image: url("data:image/svg+xml,%3Csvg viewBox='0 0 200 200' xmlns='http://www.w3.org/2000/svg'%3E%3Cfilter id='n'%3E%3CfeTurbulence type='fractalNoise' baseFrequency='0.85' numOctaves='3' stitchTiles='stitch'/%3E%3C/filter%3E%3Crect width='100%25' height='100%25' filter='url(%23n)'/%3E%3C/svg%3E");
}

/* Panoul de sticlă */
.auth-card {
  position: relative;
  box-sizing: border-box;
  width: 100%;
  max-width: 25.5rem;
  padding: 2rem 2.3rem 1.8rem;
  border-radius: 16px;
  background: linear-gradient(150deg, rgba(243, 234, 217, 0.55) 0%, rgba(231, 218, 197, 0.35) 100%);
  backdrop-filter: blur(22px) saturate(140%);
  -webkit-backdrop-filter: blur(22px) saturate(140%);
  border: 1px solid rgba(255, 248, 235, 0.5);
  box-shadow:
    0 40px 90px -25px rgba(27, 24, 20, 0.45),
    inset 0 1px 0 rgba(255, 255, 255, 0.55);
  overflow: hidden;
}

/* Reflexia de lumină (efectul "glossy") */
.auth-card::before {
  content: '';
  position: absolute;
  inset: 0;
  border-radius: inherit;
  background: linear-gradient(160deg, rgba(255, 255, 255, 0.3) 0%, rgba(255, 255, 255, 0) 38%);
  pointer-events: none;
}

.auth-card > * {
  position: relative;
}

.auth-eyebrow {
  display: block;
  text-align: center;
  font-size: 0.7rem;
  letter-spacing: 0.26em;
  color: var(--brown);
}

.auth-title {
  margin: 0.55rem 0 0;
  text-align: center;
  font-family: var(--font-serif);
  font-weight: 400;
  font-style: italic;
  font-size: 2.6rem;
  line-height: 1.05;
  color: var(--green);
}

.auth-subtitle {
  margin: 0.6rem auto 1.4rem;
  max-width: 20rem;
  text-align: center;
  font-size: 0.95rem;
  line-height: 1.55;
  color: var(--ink-soft);
  opacity: 0.85;
}

/* Câmpurile: doar o linie dedesubt, ca la chat */
.auth-card :slotted(.rf-input) {
  background: transparent;
  border: none;
  border-bottom: 1px solid rgba(69, 58, 38, 0.45);
  border-radius: 0;
  padding: 0.6rem 0.1rem;
}

.auth-card :slotted(.rf-input:focus) {
  background: transparent;
  border-bottom-color: var(--green);
  box-shadow: 0 1px 0 0 var(--green);
}

.auth-card :slotted(.rf-btn) {
  border-radius: 10px;
}

.auth-card :slotted(.rf-btn-primary) {
  background: linear-gradient(180deg, #2c4530 0%, #1f3624 100%);
  box-shadow: 0 10px 24px -12px rgba(31, 54, 36, 0.8), inset 0 1px 0 rgba(255, 255, 255, 0.12);
  transition: transform 0.2s, box-shadow 0.2s;
}

.auth-card :slotted(.rf-btn-primary:hover:not(:disabled)) {
  transform: translateY(-1px);
  box-shadow: 0 14px 28px -12px rgba(31, 54, 36, 0.9), inset 0 1px 0 rgba(255, 255, 255, 0.12);
}

.auth-card :slotted(.rf-error) {
  border-radius: 6px;
  background: rgba(139, 47, 47, 0.12);
}

/* Textul de sub panou */
.below {
  display: flex;
  flex-wrap: wrap;
  justify-content: center;
  gap: 0.6rem 1.4rem;
  padding: 0.55rem 1.1rem;
  border-radius: 999px;
  background: rgba(231, 218, 197, 0.45);
  backdrop-filter: blur(10px);
  -webkit-backdrop-filter: blur(10px);
  font-size: 0.66rem;
  letter-spacing: 0.22em;
  color: rgba(27, 24, 20, 0.7);
}

.below-link {
  color: var(--green);
  text-decoration: none;
}

.below-link:hover {
  text-decoration: underline;
}

/* Telefon */
@media (max-width: 600px) {
  .auth-page {
    justify-content: flex-start;
    padding: 1.25rem 0.9rem 2rem;
  }

  :global(.immersive) .auth-page {
    padding-top: calc(var(--nav-h, 60px) + 1.25rem);
  }

  .auth-card {
    padding: 2rem 1.35rem 1.6rem;
    border-radius: 14px;
    background: linear-gradient(150deg, rgba(243, 234, 217, 0.72) 0%, rgba(231, 218, 197, 0.55) 100%);
  }

  .auth-title {
    font-size: 2.2rem;
  }

  .below {
    font-size: 0.6rem;
  }
}
</style>
