<script setup>
// Home pe telefon.
//  - Cu cont: ecranul de zi cu zi — salutul, ținuta de azi după vreme (o versiune mică din Today),
//    apoi ghidul de stil ca înainte (uneltele sunt în Wardrobe și în butonul cu camera).
//  - Fără cont: prezentarea aplicației — ce face RetroFIT diferit de un AI obișnuit și Sign in.
import { onMounted, ref } from 'vue'
import { RouterLink, useRouter } from 'vue-router'
import AppIcon from '@/components/app/AppIcon.vue'
import GarmentTile from '@/components/app/GarmentTile.vue'
import { todayApi, wardrobeApi } from '@/api'
import { photo } from '@/lib/assets'
import { photoUrl } from '@/lib/photo'
import { currentPosition, savedPlace } from '@/lib/location'
import { todayWeather } from '@/lib/weather'
import { itemColor, itemIcon, itemName, parseColors } from '@/lib/wardrobe'
import { auth, isLoggedIn } from '@/stores/auth'

const router = useRouter()

// ținuta de azi: 'loading' | 'ready' | 'noplace' | 'error'
const today = ref(null)
const todayState = ref('loading')

const PILLARS = [
  { title: 'The fit', image: photo('pillar-fit'), section: 'rules' },
  { title: 'The palette', image: photo('pillar-palette'), section: 'colors' },
  { title: 'The details', image: photo('pillar-details'), section: 'tips' }
]

const FEATURES = [
  { icon: 'bag', title: 'Should I buy it?', text: 'Photograph a piece in the shop. See duplicates, new outfits and the real cost per wear — before you pay.' },
  { icon: 'calendar', title: 'What to wear today', text: 'An outfit from your own clothes, picked for today’s weather and what you haven’t worn lately.' },
  { icon: 'image', title: 'Recreate a look', text: 'Saw an outfit you love? We find each piece in your wardrobe and show what’s missing.' },
  { icon: 'mic', title: 'A stylist that knows your closet', text: 'Ask in any language, by text or voice. Every answer is built from the clothes you own.' }
]

function greeting() {
  const h = new Date().getHours()
  if (h < 12) return 'Good morning'
  if (h < 18) return 'Good afternoon'
  return 'Good evening'
}
const firstName = (auth.user?.username || '').split(/\s+/)[0]
const initials = (auth.user?.username || '?').split(/\s+/).filter(Boolean).slice(0, 2).map((w) => w[0].toUpperCase()).join('')
const dateLabel = new Date().toLocaleDateString('en-GB', { weekday: 'long', day: 'numeric', month: 'long' })
const round = (n) => Math.round(n)

// Locul: orașul salvat sau locația, doar dacă ai dat deja voie (Home nu cere permisiuni; asta face pagina Today)
async function knownPlace() {
  const saved = savedPlace()
  if (saved) return saved
  try {
    const perm = await navigator.permissions?.query({ name: 'geolocation' })
    if (perm?.state === 'granted') return await currentPosition()
  } catch { /* browser fără Permissions API */ }
  return null
}

async function loadToday() {
  try {
    // garderobă goală → îi arătăm cum începe (hainele lui sau garderoba demo), nu o ținută care nu există
    const list = await wardrobeApi.list().catch(() => null)
    if (list && list.length === 0) { todayState.value = 'empty'; return }
    const place = await knownPlace()
    if (!place) { todayState.value = 'noplace'; return }
    const weather = await todayWeather(place.lat, place.lon)
    today.value = await todayApi.get(place.lat, place.lon, 0, weather)
    todayState.value = 'ready'
  } catch {
    todayState.value = 'error'
  }
}

const sampleBusy = ref(false)
async function trySample() {
  sampleBusy.value = true
  try {
    await wardrobeApi.addSample()
    todayState.value = 'loading'
    await loadToday()
  } catch {
    router.push('/wardrobe')
  } finally {
    sampleBusy.value = false
  }
}

onMounted(() => {
  if (!isLoggedIn.value) return
  loadToday()
})
</script>

<template>
  <!-- ===================== cu cont ===================== -->
  <div v-if="isLoggedIn" class="screen home">
    <header class="hello">
      <div class="hello-text">
        <p class="kicker">{{ dateLabel }}</p>
        <h1 class="hello-title">{{ greeting() }}<template v-if="firstName">, {{ firstName }}</template></h1>
      </div>
      <RouterLink to="/account" class="avatar-btn" aria-label="Account">{{ initials }}</RouterLink>
    </header>

    <!-- ținuta de azi -->
    <!-- garderobă goală: două feluri de a începe -->
    <section v-if="todayState === 'empty'" class="green-card today-card">
      <p class="kicker light">Let's get you dressed</p>
      <p class="start-title">Your wardrobe is empty.</p>
      <p class="today-text">Photograph your clothes (several in one photo works too), or explore RetroFIT right now with a sample wardrobe.</p>
      <div class="start-actions">
        <button class="gold-btn" type="button" :disabled="sampleBusy" @click="trySample">{{ sampleBusy ? 'Adding…' : 'Try a sample wardrobe' }}</button>
        <button class="start-link" type="button" @click="router.push('/add-pieces')">Add my clothes</button>
      </div>
    </section>

    <RouterLink v-else to="/today" class="green-card today-card">
      <div class="today-top">
        <p class="kicker light">Today’s outfit</p>
        <span v-if="todayState === 'ready' && today?.weather" class="today-weather">
          <span class="today-temp">{{ round(today.weather.tempMax) }}°</span>
          <span class="today-sum">{{ today.weather.summary }}</span>
        </span>
      </div>

      <div v-if="todayState === 'loading'" class="today-tiles">
        <span v-for="n in 4" :key="n" class="tile-ghost"></span>
      </div>
      <div v-else-if="todayState === 'ready' && today?.items?.length" class="today-tiles">
        <div v-for="i in today.items.slice(0, 4)" :key="i.id" class="today-tile">
          <GarmentTile :icon="itemIcon(i)" :swatches="parseColors(itemColor(i)).slice(0, 1)" :photo="photoUrl(i)" size="sm" />
          <span>{{ itemName(i) }}</span>
        </div>
      </div>
      <p v-else-if="todayState === 'noplace'" class="today-text">Set your city once and get an outfit for today’s weather, every morning.</p>
      <p v-else-if="todayState === 'ready'" class="today-text">{{ today?.message || 'Add a few more pieces to get an outfit for today.' }}</p>
      <p v-else class="today-text">Open Today to see what to wear.</p>

      <span class="today-cta">
        {{ todayState === 'noplace' ? 'Set my city' : todayState === 'ready' && today?.items?.length ? 'See why · I wore this' : 'Open Today' }}
        <AppIcon name="arrow" :size="16" />
      </span>
    </RouterLink>

    <!-- ghidul de stil, ca înainte: The fit / The palette / The details -->
    <section class="stack" style="gap: 18px">
      <div class="divider">THE WELL-DRESSED MAN</div>
      <div class="pillars">
        <RouterLink v-for="p in PILLARS" :key="p.title" :to="{ path: '/guide', query: { section: p.section } }" class="pillar">
          <img :src="p.image" alt="" loading="lazy" />
          <div class="pillar-shade"></div>
          <div class="pillar-label">
            <span>{{ p.title.toUpperCase() }}</span>
            <AppIcon name="arrow" :size="18" color="var(--gold-light)" />
          </div>
        </RouterLink>
      </div>
    </section>
  </div>

  <!-- ===================== fără cont ===================== -->
  <div v-else class="screen home">
    <div class="brand-row">
      <span class="brand">RetroFit</span>
      <span class="brand-tag">SARTORIAL &amp; VINTAGE</span>
    </div>

    <section class="intro">
      <div class="hero">
        <img :src="photo('home-hero')" alt="" />
        <div class="hero-shade"></div>
        <p class="hero-greeting">{{ greeting() }}</p>
      </div>
      <div class="intro-text">
        <p class="kicker">Your wardrobe, with a stylist inside</p>
        <h1 class="title-xl">Elegance is never accidental.</h1>
        <p class="lead">Photograph the clothes you own. RetroFIT tells you what to wear, what to buy — and what not to.</p>
      </div>
    </section>

    <section class="features">
      <div v-for="f in FEATURES" :key="f.title" class="feature">
        <span class="quick-icon"><AppIcon :name="f.icon" :size="20" /></span>
        <div class="feature-text">
          <span class="feature-title">{{ f.title }}</span>
          <span class="feature-sub">{{ f.text }}</span>
        </div>
      </div>
    </section>

    <section class="green-card join">
      <p class="kicker light">Free · takes a minute</p>
      <p class="join-text">Build your digital wardrobe and get advice made from the clothes you already own.</p>
      <button class="gold-btn block" type="button" @click="router.push('/register')">Create your wardrobe</button>
      <button class="join-link" type="button" @click="router.push('/login')">I already have an account</button>
    </section>

    <section class="stack" style="gap: 18px">
      <div class="divider">THE WELL-DRESSED MAN</div>
      <div class="pillars">
        <RouterLink v-for="p in PILLARS" :key="p.title" :to="{ path: '/guide', query: { section: p.section } }" class="pillar">
          <img :src="p.image" alt="" loading="lazy" />
          <div class="pillar-shade"></div>
          <div class="pillar-label">
            <span>{{ p.title.toUpperCase() }}</span>
            <AppIcon name="arrow" :size="18" color="var(--gold-light)" />
          </div>
        </RouterLink>
      </div>
    </section>
  </div>
</template>

<style scoped>
/* ---- cu cont ---- */
.hello { display: flex; align-items: center; justify-content: space-between; gap: 12px; padding-top: 4px; }
.hello-text { display: flex; flex-direction: column; gap: 4px; min-width: 0; }
.avatar-btn { width: 46px; height: 46px; flex-shrink: 0; border-radius: 50%; display: grid; place-items: center; background: linear-gradient(135deg, #2e4b35, #1b2d1e); color: var(--gold-light); font-family: var(--serif); font-style: italic; font-size: 17px; text-decoration: none; box-shadow: 0 6px 16px rgba(19, 33, 24, 0.25); }
.hello-title { margin: 0; font-family: var(--serif); font-style: italic; font-weight: 600; font-size: 32px; line-height: 1.15; color: var(--ink); }

.today-card { display: flex; flex-direction: column; gap: 14px; color: #fff8ec; text-decoration: none; transition: transform 0.15s; }
.today-card:active { transform: scale(0.99); }
.start-title { margin: 0; font-family: var(--serif); font-style: italic; font-weight: 600; font-size: 26px; line-height: 1.2; color: #fff8ec; }
.start-actions { display: flex; flex-direction: column; gap: 8px; margin-top: 4px; }
.start-actions .gold-btn { width: 100%; margin: 0; }
.start-link { height: 44px; border: 1px solid rgba(229, 201, 155, 0.5); border-radius: 999px; background: transparent; color: var(--gold-light); font: inherit; font-weight: 600; font-size: 12.5px; letter-spacing: 1.2px; text-transform: uppercase; cursor: pointer; }
.today-top { display: flex; align-items: center; justify-content: space-between; gap: 10px; }
.today-weather { display: flex; align-items: baseline; gap: 8px; }
.today-temp { font-family: var(--serif); font-size: 30px; line-height: 1; color: #fff8ec; }
.today-sum { font-size: 12.5px; color: rgba(244, 238, 228, 0.75); }
.today-tiles { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 8px; }
.today-tile { display: flex; flex-direction: column; gap: 6px; min-width: 0; }
.today-tile span { font-size: 11px; line-height: 1.25; color: rgba(244, 238, 228, 0.85); display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; }
.tile-ghost { aspect-ratio: 1; border-radius: 14px; background: rgba(255, 248, 236, 0.08); animation: pulse 1.2s ease-in-out infinite; }
@keyframes pulse { 50% { opacity: 0.5; } }
.today-text { margin: 0; font-size: 14.5px; line-height: 1.5; color: rgba(244, 238, 228, 0.85); }
.today-cta { display: inline-flex; align-items: center; gap: 8px; align-self: flex-start; font-weight: 600; font-size: 12.5px; letter-spacing: 1.4px; text-transform: uppercase; color: var(--gold-light); }

.quick-icon { width: 40px; height: 40px; flex-shrink: 0; margin-bottom: 6px; border-radius: 13px; display: grid; place-items: center; background: linear-gradient(135deg, #2e4b35, #1b2d1e); color: var(--gold-light); }



/* ---- fără cont ---- */
.features { display: flex; flex-direction: column; gap: 10px; }
.feature { display: flex; gap: 14px; align-items: flex-start; padding: 14px; border-radius: 20px; background: rgba(251, 248, 243, 0.95); border: 1px solid #fff; box-shadow: 0 6px 18px rgba(58, 46, 28, 0.06); }
.feature .quick-icon { margin: 0; }
.feature-text { display: flex; flex-direction: column; gap: 3px; }
.feature-title { font-family: var(--serif); font-weight: 600; font-size: 16.5px; color: var(--ink); }
.feature-sub { font-size: 13.5px; line-height: 1.45; color: var(--text); }
.join { display: flex; flex-direction: column; gap: 12px; }
.join-text { margin: 0 0 4px; font-size: 15px; line-height: 1.5; color: rgba(244, 238, 228, 0.88); }
.join-link { border: 0; background: none; font: inherit; font-weight: 600; font-size: 13.5px; color: var(--gold-light); text-decoration: underline; cursor: pointer; padding: 6px; }
</style>

<style scoped>
.brand-row { display: flex; align-items: baseline; gap: 10px; }
.brand { font-family: var(--serif); font-weight: 600; font-size: 26px; color: var(--ink); }
.brand-tag { font-weight: 500; font-size: 9px; letter-spacing: 2.2px; color: var(--text); }

.intro { display: flex; flex-direction: column; gap: 18px; }
.hero { position: relative; aspect-ratio: 3 / 2; border-radius: 24px; overflow: hidden; background: var(--surface-alt); }
.hero img { width: 100%; height: 100%; object-fit: cover; object-position: top; }
.hero-shade { position: absolute; inset: 0; background: linear-gradient(transparent, rgba(19, 33, 24, 0.55)); }
.hero-greeting { position: absolute; left: 18px; bottom: 18px; margin: 0; font-family: var(--serif); font-style: italic; font-size: 22px; color: #fff8ec; }
.intro-text { display: flex; flex-direction: column; gap: 8px; }
.archive { margin-top: 18px; }

.stats { display: flex; align-items: center; margin: 14px 0 20px; }
.stat { flex: 1; display: flex; flex-direction: column; }
.stat-value { font-family: var(--serif); font-style: italic; font-size: 38px; color: #fff8ec; line-height: 1.2; }
.stat-label { font-size: 12.5px; color: rgba(244, 238, 228, 0.7); }
.stat-divider { width: 1px; align-self: stretch; background: rgba(229, 201, 155, 0.25); margin: 0 18px; }
.guest-text { margin: 12px 0 18px; font-size: 15px; line-height: 1.5; color: rgba(244, 238, 228, 0.85); }

.pillars { display: flex; flex-direction: column; gap: 18px; }
.pillar { position: relative; height: 210px; border-radius: 22px; overflow: hidden; background: var(--surface-alt); transition: transform 0.2s; }
.pillar:hover { transform: translateY(-3px); }
.pillar img { width: 100%; height: 100%; object-fit: cover; object-position: top; transition: transform 0.5s; }
.pillar:hover img { transform: scale(1.04); }
.pillar-shade { position: absolute; inset: 0; background: linear-gradient(transparent 45%, rgba(19, 33, 24, 0.7)); }
.pillar-label {
  position: absolute;
  left: 18px;
  right: 18px;
  bottom: 18px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-weight: 600;
  font-size: 13px;
  letter-spacing: 3px;
  color: #fff8ec;
}

.advisor { display: flex; flex-direction: column; align-items: center; text-align: center; }
.advisor-badge {
  width: 56px;
  height: 56px;
  border-radius: 50%;
  border: 1px solid rgba(229, 201, 155, 0.45);
  display: grid;
  place-items: center;
  margin-bottom: 12px;
}
.advisor-text { margin: 10px 0 18px; font-size: 15px; line-height: 1.55; color: rgba(244, 238, 228, 0.85); max-width: 560px; }

@media (min-width: 821px) {
  .brand-row { display: none; }
  .intro { display: grid; grid-template-columns: 1.15fr 1fr; gap: 40px; align-items: center; }
  .hero { aspect-ratio: 4 / 3.4; border-radius: 28px; }
  .hero-greeting { font-size: 28px; left: 26px; bottom: 24px; }
  .pillars { display: grid; grid-template-columns: repeat(3, 1fr); gap: 22px; }
  .pillar { height: 340px; }
  .advisor .gold-btn { max-width: 360px; }
}
</style>
