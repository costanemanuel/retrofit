<script setup>
// Insights — ce porți DE FAPT: calculat de backend din Outfit Journal și din prețurile pieselor (GET /api/insights).
//  - cifrele mari: garderoba activă, bani "blocați", ținute luna asta, streak
//  - cost per wear real (cele mai bune / cele mai scumpe cumpărături), cele mai purtate piese
//  - nepurtate de 60+ zile și ce poți vinde / dona
// Aceeași pagină pe PC și pe telefon; are stilurile ei.
import { computed, onMounted, ref } from 'vue'
import { RouterLink } from 'vue-router'
import AppIcon from '@/components/app/AppIcon.vue'
import GarmentTile from '@/components/app/GarmentTile.vue'
import NextBestBuy from '@/components/app/NextBestBuy.vue'
import { insightsApi } from '@/api'
import { photoUrl } from '@/lib/photo'
import { itemColor, itemIcon, itemName, parseColors } from '@/lib/wardrobe'

const data = ref(null)
const error = ref('')

onMounted(async () => {
  try {
    data.value = await insightsApi.get()
  } catch (e) {
    error.value = e.message || 'Could not load your insights.'
  }
})

const money = (n) => (n == null ? '—' : Number(n).toLocaleString(undefined, { maximumFractionDigits: 2 }))
const tile = (i) => ({ icon: itemIcon(i), swatches: parseColors(itemColor(i)).slice(0, 1), photo: photoUrl(i) })
const since = (s) => (s.lastWorn ? `Last worn ${s.daysSince} days ago` : `Never worn · added ${s.daysSince} days ago`)
const maxShare = computed(() => Math.max(1, ...(data.value?.categories ?? []).map((c) => c.share)))
</script>

<template>
  <div class="insights">
    <header class="head">
      <div>
        <p class="kicker">What you really wear</p>
        <h1 class="title">Insights</h1>
      </div>
      <RouterLink to="/today" class="dark small-btn"><AppIcon name="calendar" :size="16" />Today’s outfit</RouterLink>
    </header>

    <p v-if="error" class="error">{{ error }}</p>
    <div v-if="!data && !error" class="spin"></div>

    <template v-if="data">
      <!-- concluziile -->
      <section class="hero">
        <ul class="headlines">
          <li v-for="h in data.headlines" :key="h">{{ h }}</li>
        </ul>
      </section>

      <!-- cifrele mari -->
      <section class="numbers">
        <div class="number">
          <span class="big">{{ data.activePercent }}%</span>
          <span class="small">of your wardrobe worn in the last 30 days ({{ data.activeLast30 }} of {{ data.totalItems }})</span>
        </div>
        <div class="number">
          <span class="big">{{ money(data.stuckValue) }} <em>lei</em></span>
          <span class="small">in pieces not worn for 60+ days</span>
        </div>
        <div class="number">
          <span class="big">{{ data.outfitsThisMonth }}</span>
          <span class="small">outfits logged this month · {{ data.outfitsLogged }} in total</span>
        </div>
        <div class="number">
          <span class="big">{{ data.streak }}</span>
          <span class="small">day streak{{ data.streak ? '' : ' — log today to start one' }}</span>
        </div>
      </section>

      <NextBestBuy />

      <div class="grid">
        <!-- cost per wear -->
        <section class="panel">
          <p class="label">Best value · real cost per wear</p>
          <p v-if="!data.bestValue.length" class="muted">Appears once a priced piece has been worn 3 times or more. Add prices and log what you wear.</p>
          <div v-for="s in data.bestValue" :key="s.item.id" class="row">
            <GarmentTile v-bind="tile(s.item)" size="sm" />
            <div class="row-info">
              <span class="row-name">{{ itemName(s.item) }}</span>
              <span class="row-meta">{{ money(s.price) }} lei ÷ {{ s.wears }} wear{{ s.wears === 1 ? '' : 's' }}</span>
            </div>
            <span class="row-value good">{{ money(s.costPerWear) }} lei</span>
          </div>
        </section>

        <section class="panel">
          <p class="label">Most expensive per wear</p>
          <p v-if="!data.worstValue.length" class="muted">Add prices to your pieces to see this.</p>
          <div v-for="s in data.worstValue" :key="s.item.id" class="row">
            <GarmentTile v-bind="tile(s.item)" size="sm" />
            <div class="row-info">
              <span class="row-name">{{ itemName(s.item) }}</span>
              <span class="row-meta">{{ money(s.price) }} lei ÷ {{ Math.max(1, s.wears) }} wear{{ s.wears === 1 ? '' : 's' }}</span>
            </div>
            <span class="row-value bad">{{ money(s.costPerWear) }} lei</span>
          </div>
        </section>

        <!-- cele mai purtate -->
        <section class="panel">
          <p class="label">Most worn</p>
          <p v-if="!data.mostWorn.length" class="muted">Nothing logged yet — use “I wore this” on the Today page.</p>
          <div v-for="s in data.mostWorn" :key="s.item.id" class="row">
            <GarmentTile v-bind="tile(s.item)" size="sm" />
            <div class="row-info">
              <span class="row-name">{{ itemName(s.item) }}</span>
              <span class="row-meta">Last worn {{ s.daysSince === 0 ? 'today' : s.daysSince === 1 ? 'yesterday' : `${s.daysSince} days ago` }}</span>
            </div>
            <span class="row-value">{{ s.wears }}×</span>
          </div>
        </section>

        <!-- categorii -->
        <section class="panel">
          <p class="label">Where your wears go</p>
          <p class="muted small-note">Share of everything you logged, by category · number of pieces you own in brackets.</p>
          <div v-for="c in data.categories" :key="c.category" class="bar-row">
            <span class="bar-name">{{ c.category }} <em>({{ c.items }})</em></span>
            <span class="bar"><span class="bar-fill" :style="{ width: `${(c.share / maxShare) * 100}%` }"></span></span>
            <span class="bar-value">{{ c.share }}%</span>
          </div>
        </section>

        <!-- nepurtate -->
        <section class="panel warn">
          <p class="label">Not worn for 60+ days</p>
          <p v-if="!data.unworn.length" class="muted">Everything gets worn. Nicely done.</p>
          <div v-for="s in data.unworn" :key="s.item.id" class="row">
            <GarmentTile v-bind="tile(s.item)" size="sm" />
            <div class="row-info">
              <span class="row-name">{{ itemName(s.item) }}</span>
              <span class="row-meta">{{ since(s) }}</span>
            </div>
            <span v-if="s.price" class="row-value">{{ money(s.price) }} lei</span>
          </div>
        </section>

        <!-- vinde / donează -->
        <section class="panel">
          <p class="label">Ready to let go</p>
          <p v-if="!data.letGo.length" class="muted">Nothing to let go of right now.</p>
          <div v-for="s in data.letGo" :key="s.item.id" class="row">
            <GarmentTile v-bind="tile(s.item)" size="sm" />
            <div class="row-info">
              <span class="row-name">{{ itemName(s.item) }}</span>
              <span class="row-meta">{{ s.note }}</span>
            </div>
            <span :class="['tag', s.action.toLowerCase()]">{{ s.action === 'SELL' ? 'Sell' : 'Donate' }}</span>
          </div>
        </section>
      </div>
    </template>
  </div>
</template>

<style scoped>
.insights {
  max-width: 980px;
  margin: 0 auto;
  padding: 0.75rem 1.25rem 3.75rem;
  display: flex;
  flex-direction: column;
  gap: 1rem;
  font-family: 'Inter', system-ui, sans-serif;
  color: #4a4033;
  box-sizing: border-box;
}
.insights * { box-sizing: border-box; }
.head { display: flex; align-items: flex-end; justify-content: space-between; gap: 0.75rem; flex-wrap: wrap; }
.kicker { margin: 0; font-size: 0.66rem; font-weight: 500; letter-spacing: 0.16rem; text-transform: uppercase; color: #7a6048; }
.title { margin: 0.25rem 0 0; font-family: 'Playfair Display', Georgia, serif; font-style: italic; font-weight: 600; font-size: 2.4rem; color: #1b2d1e; }

.hero { border-radius: 1.625rem; padding: 1.5rem 1.375rem; background: linear-gradient(135deg, #2e4b35 0%, #1b2d1e 60%, #132119 100%); box-shadow: 0 0.75rem 1.875rem rgba(19, 33, 25, 0.3); }
.headlines { margin: 0; padding-left: 1.125rem; display: flex; flex-direction: column; gap: 0.5rem; font-family: 'Playfair Display', Georgia, serif; font-size: 1.1rem; line-height: 1.45; color: #fff8ec; }
.headlines li::marker { color: #e5c99b; }

.numbers { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 0.75rem; }
.number { display: flex; flex-direction: column; gap: 0.25rem; padding: 1rem; border-radius: 1.25rem; background: rgba(251, 248, 243, 0.95); border: 1px solid #fff; box-shadow: 0 0.375rem 1.125rem rgba(58, 46, 28, 0.07); }
.big { font-family: 'Playfair Display', Georgia, serif; font-weight: 600; font-size: 2rem; line-height: 1; color: #1b2d1e; }
.big em { font-style: normal; font-size: 1rem; }
.small { font-size: 0.8rem; line-height: 1.4; color: #968a7a; }

.grid { display: flex; flex-direction: column; gap: 0.875rem; }
.panel { border-radius: 1.25rem; padding: 1rem; background: rgba(251, 248, 243, 0.92); border: 1px solid #fff; box-shadow: 0 0.375rem 1.125rem rgba(58, 46, 28, 0.07); display: flex; flex-direction: column; gap: 0.625rem; }
.panel.warn { border-left: 4px solid #9a3426; }
.label { margin: 0; font-size: 0.69rem; font-weight: 600; letter-spacing: 0.1rem; text-transform: uppercase; color: #7a6048; }
.muted { margin: 0; font-size: 0.85rem; line-height: 1.5; color: #968a7a; }
.row { display: grid; grid-template-columns: 3.5rem 1fr auto; gap: 0.75rem; align-items: center; }
.row :deep(.tile) { width: 3.5rem; }
.row-info { display: flex; flex-direction: column; gap: 0.1rem; min-width: 0; }
.row-name { font-family: 'Playfair Display', Georgia, serif; font-weight: 600; font-size: 0.95rem; color: #1b2d1e; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.row-meta { font-size: 0.75rem; color: #968a7a; }
.row-value { font-family: 'Playfair Display', Georgia, serif; font-weight: 600; font-size: 1rem; color: #1b2d1e; white-space: nowrap; }
.row-value.good { color: #2e6b3f; }
.row-value.bad { color: #9a3426; }
.tag { padding: 0.25rem 0.625rem; border-radius: 999px; font-size: 0.7rem; font-weight: 600; letter-spacing: 0.06rem; text-transform: uppercase; color: #fff; }
.tag.sell { background: #a9823f; }
.tag.donate { background: #2e6b3f; }
.bar-row { display: grid; grid-template-columns: 9rem 1fr 2.5rem; gap: 0.625rem; align-items: center; font-size: 0.85rem; }
.bar-name em { font-style: normal; color: #968a7a; font-size: 0.75rem; }
.bar { height: 0.5rem; border-radius: 999px; background: rgba(27, 45, 30, 0.08); overflow: hidden; }
.bar-fill { display: block; height: 100%; border-radius: 999px; background: #a9823f; }
.bar-value { text-align: right; font-weight: 600; color: #1b2d1e; }

.dark { display: inline-flex; align-items: center; justify-content: center; gap: 0.5rem; min-height: 2.875rem; padding: 0 1.125rem; border: 0; border-radius: 0.875rem; background: linear-gradient(180deg, #2e4733, #1b2d1e); color: #f4eee4; font: inherit; font-weight: 600; font-size: 0.75rem; letter-spacing: 0.1rem; text-transform: uppercase; text-decoration: none; }
.error { margin: 0; padding: 0.75rem 0.875rem; border-left: 3px solid #9a3426; border-radius: 0.625rem; background: rgba(154, 52, 38, 0.08); color: #9a3426; font-size: 0.875rem; }
.spin { width: 1.75rem; height: 1.75rem; margin: 1.875rem auto; border-radius: 50%; border: 3px solid rgba(27, 45, 30, 0.15); border-top-color: #1b2d1e; animation: spin 0.8s linear infinite; }
@keyframes spin { to { transform: rotate(360deg); } }

@media (min-width: 821px) {
  .insights { max-width: 110rem; padding: 2rem 3.5rem 3.75rem; gap: 1.25rem; }
  .title { font-size: 3rem; }
  .hero { padding: 2rem 2.5rem; }
  .numbers { grid-template-columns: repeat(4, minmax(0, 1fr)); }
  .grid { display: block; columns: 2; column-gap: 0.875rem; }
  .grid > .panel { break-inside: avoid; margin-bottom: 0.875rem; }
}

@media (min-width: 1300px) {
  .grid { columns: 3; }
}
.small-note { margin: -0.25rem 0 0.25rem; font-size: 0.78rem; }
</style>
