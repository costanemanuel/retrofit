<script setup>
// Rama paginilor Sign in / Create account — aceeași ca în aplicația mobilă:
// cei doi domni din atelier sus, iar peste partea de jos a ilustrației urcă un panou de sticlă mată.
// Pe PC: ilustrația ocupă stânga ecranului, panoul de sticlă stă în dreapta.
import { photo } from '@/lib/assets'

defineProps({
  eyebrow: { type: String, required: true },
  title: { type: String, required: true },
  subtitle: { type: String, required: true }
})

const hero = photo('auth-hero')
</script>

<template>
  <div class="auth">
    <div class="hero">
      <img :src="hero" alt="" />
      <div class="fade-top"></div>
      <div class="fade-bottom"></div>
      <div class="brand">
        <span class="brand-name">RetroFit</span>
        <span class="brand-tag">SARTORIAL &amp; VINTAGE</span>
      </div>
    </div>

    <div class="panel-wrap">
      <div class="panel">
        <p class="a-eyebrow">{{ eyebrow }}</p>
        <h1 class="a-title">{{ title }}</h1>
        <p class="a-subtitle">{{ subtitle }}</p>
        <div class="a-body"><slot /></div>
      </div>
      <div class="a-footer"><slot name="footer" /></div>
    </div>
  </div>
</template>

<style scoped>
.auth { min-height: 100vh; min-height: 100dvh; background: var(--bg); padding-bottom: 28px; }
.hero { position: relative; overflow: hidden; aspect-ratio: 1080 / 1184; max-height: 78vh; animation: fade 0.6s ease both; }
.hero img { width: 100%; height: 100%; object-fit: cover; object-position: top; }
.fade-top { position: absolute; inset: 0 0 auto; height: 110px; background: linear-gradient(rgba(244, 238, 228, 0.92), rgba(244, 238, 228, 0)); }
.fade-bottom { position: absolute; inset: auto 0 0; height: 38%; background: linear-gradient(rgba(244, 238, 228, 0), rgba(244, 238, 228, 0.75) 55%, var(--bg)); }
.brand { position: absolute; top: calc(14px + env(safe-area-inset-top)); left: 0; right: 0; display: flex; flex-direction: column; align-items: center; }
.brand-name { font-family: var(--serif); font-weight: 600; font-size: 26px; color: var(--ink); letter-spacing: 0.3px; }
.brand-tag { font-weight: 500; font-size: 9.5px; letter-spacing: 2.4px; color: var(--text); margin-top: -2px; }

.panel-wrap { position: relative; margin-top: -118px; padding: 0 18px; animation: rise 0.55s 0.15s ease both; }
.panel {
  max-width: 460px;
  margin: 0 auto;
  border-radius: 30px;
  padding: 30px 26px 28px;
  display: flex;
  flex-direction: column;
  align-items: center;
  background: rgba(250, 246, 238, 0.8);
  border: 1px solid rgba(255, 255, 255, 0.7);
  -webkit-backdrop-filter: blur(20px);
  backdrop-filter: blur(20px);
  box-shadow: 0 18px 40px rgba(58, 46, 28, 0.12);
}
.a-eyebrow { margin: 0; font-weight: 500; font-size: 11px; letter-spacing: 3.2px; color: var(--text); }
.a-title { margin: 6px 0 0; font-family: var(--serif); font-style: italic; font-weight: 600; font-size: 40px; line-height: 1.25; color: var(--ink); }
.a-subtitle { margin: 4px 0 0; font-size: 15px; line-height: 1.45; color: var(--text); text-align: center; }
.a-body { align-self: stretch; display: flex; flex-direction: column; gap: 20px; margin-top: 26px; }
.a-footer { margin-top: 22px; text-align: center; }

@media (min-width: 821px) {
  .auth { display: grid; grid-template-columns: minmax(0, 1.05fr) minmax(460px, 1fr); padding: 0; }
  .hero { aspect-ratio: auto; max-height: none; height: 100vh; position: sticky; top: 0; }
  .fade-bottom { inset: 0 0 0 auto; width: 30%; height: 100%; background: linear-gradient(90deg, rgba(244, 238, 228, 0), var(--bg)); }
  .brand { top: 28px; left: 36px; right: auto; align-items: flex-start; }
  .panel-wrap { margin: 0; padding: 40px 48px; display: flex; flex-direction: column; justify-content: center; min-height: 100vh; }
  .panel { width: 100%; padding: 40px 38px 34px; }
}

@keyframes fade { from { opacity: 0; } to { opacity: 1; } }
@keyframes rise { from { opacity: 0; transform: translateY(18px); } to { opacity: 1; transform: none; } }
</style>
