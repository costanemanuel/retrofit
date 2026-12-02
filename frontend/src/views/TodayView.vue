<script setup>
// "Today" — ținuta zilei din garderoba ta, după vremea de azi din locul tău.
//  - locul: orașul salvat de tine sau locația browserului (lib/location.js)
//  - backend-ul alege ținuta (vreme + ce ai purtat recent + regulile de culoare) → GET /api/today
//  - "Another one" = următoarea variantă; "I wore this" = se salvează în Outfit Journal (POST /api/outfits)
// Aceeași pagină pe PC și pe telefon; are stilurile ei.
import { onMounted, ref } from 'vue'
import { RouterLink } from 'vue-router'
import AppIcon from '@/components/app/AppIcon.vue'
import GarmentTile from '@/components/app/GarmentTile.vue'
import { outfitsApi, todayApi, wardrobeApi } from '@/api'
import { getPlace, savePlace } from '@/lib/location'
import { findPlace, todayWeather } from '@/lib/weather'
import { photoUrl } from '@/lib/photo'
import { itemCategory, itemColor, itemIcon, itemName, parseColors } from '@/lib/wardrobe'

const place = ref(null) // { name, lat, lon }
const result = ref(null)
const option = ref(0)
const loading = ref(true)
const error = ref('')
const askCity = ref(false)
const cityInput = ref('')
const cityBusy = ref(false)
const worn = ref(false)
const busy = ref(false)

const todayLabel = new Date().toLocaleDateString('en-GB', { weekday: 'long', day: 'numeric', month: 'long' })
const isoToday = () => {
  const d = new Date()
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
}

onMounted(async () => {
  try {
    place.value = await getPlace()
    await load()
  } catch {
    // fără locație (refuzată / indisponibilă) → cerem orașul
    loading.value = false
    askCity.value = true
  }
})

async function load() {
  loading.value = true
  error.value = ''
  try {
    // vremea o ia browserul (vezi lib/weather.js); dacă nu reușește, o caută backend-ul
    const weather = await todayWeather(place.value.lat, place.value.lon)
    result.value = await todayApi.get(place.value.lat, place.value.lon, option.value, weather)
    worn.value = false
  } catch (e) {
    error.value = e.message || 'Could not get today’s outfit.'
  } finally {
    loading.value = false
  }
}

function another() {
  option.value++
  load()
}

async function setCity() {
  if (!cityInput.value.trim()) return
  cityBusy.value = true
  error.value = ''
  try {
    const p = (await findPlace(cityInput.value)) ?? (await todayApi.place(cityInput.value))
    place.value = { name: p.country ? `${p.name}, ${p.country}` : p.name, lat: p.lat, lon: p.lon }
    savePlace(place.value)
    askCity.value = false
    cityInput.value = ''
    option.value = 0
    await load()
  } catch (e) {
    error.value = e.message || 'Could not find that place.'
  } finally {
    cityBusy.value = false
  }
}

// „All clean”: toate piesele ies de la spălat, apoi refacem ținuta (pot intra din nou în variante)
async function allClean() {
  busy.value = true
  try {
    await wardrobeApi.clearLaundry()
    await load()
  } catch (e) {
    error.value = e.message || 'Could not update your pieces.'
  } finally {
    busy.value = false
  }
}

async function wearIt() {
  busy.value = true
  error.value = ''
  try {
    await outfitsApi.create({
      title: `Today · ${todayLabel}`,
      occasion: 'Everyday',
      wornDate: isoToday(),
      itemIds: result.value.items.map((i) => i.id)
    })
    worn.value = true
  } catch (e) {
    error.value = e.message || 'Could not save it to your journal.'
  } finally {
    busy.value = false
  }
}

const round = (n) => Math.round(n)
const ROLES = { Outerwear: 'Layer', Tailoring: 'Layer', Tops: 'Top', Bottoms: 'Bottom', Footwear: 'Shoes' }
const roleOf = (i) => ROLES[itemCategory(i)] ?? ''
</script>

<template>
  <div class="today">
    <!-- vremea + locul -->
    <section class="hero">
      <p class="kicker light">{{ todayLabel }}</p>
      <h1 class="hero-title">What to wear today</h1>
      <div v-if="result?.weather" class="weather">
        <span class="temp">{{ round(result.weather.tempMax) }}°</span>
        <div class="weather-text">
          <span class="weather-main">{{ result.weather.summary }} · {{ result.climate }}</span>
          <span class="weather-sub">
            {{ round(result.weather.tempMin) }}° to {{ round(result.weather.tempMax) }}°C · rain {{ result.weather.precipitation }}%
          </span>
        </div>
      </div>
      <div class="place-row">
        <AppIcon name="home" :size="15" />
        <span>{{ place?.name || 'No place set' }}</span>
        <button class="link" type="button" @click="askCity = !askCity">{{ askCity ? 'Cancel' : 'Change city' }}</button>
      </div>
      <form v-if="askCity" class="city" @submit.prevent="setCity">
        <input v-model="cityInput" placeholder="e.g. Cluj-Napoca" autocomplete="address-level2" />
        <button class="gold" type="submit" :disabled="cityBusy">{{ cityBusy ? 'Looking…' : 'Use this city' }}</button>
      </form>
    </section>

    <p v-if="error" class="error">{{ error }}</p>
    <div v-if="result?.inLaundry && !loading" class="laundry-note">
      <span>{{ result.inLaundry }} piece{{ result.inLaundry === 1 ? ' is' : 's are' }} in the laundry and left out today.</span>
      <button class="link dark-link" type="button" :disabled="busy" @click="allClean">All clean</button>
    </div>
    <div v-if="loading" class="spin"></div>

    <template v-else-if="result">
      <!-- nu se poate face nicio ținută -->
      <section v-if="!result.items.length" class="panel">
        <p class="label">No outfit for this weather yet</p>
        <p class="muted">{{ result.message }}</p>
        <RouterLink to="/wardrobe" class="dark as-link">Open wardrobe</RouterLink>
      </section>

      <template v-else>
        <section class="outfit">
          <div v-for="i in result.items" :key="i.id" class="piece">
            <GarmentTile :icon="itemIcon(i)" :swatches="parseColors(itemColor(i)).slice(0, 1)" :photo="photoUrl(i)" />
            <span class="role">{{ roleOf(i) }}</span>
            <span class="name">{{ itemName(i) }}</span>
          </div>
        </section>

        <section class="panel">
          <p class="label">Why this outfit</p>
          <ul class="reasons">
            <li v-for="r in result.reasons" :key="r">{{ r }}</li>
          </ul>
          <p class="muted small">
            {{ result.options > 1 ? `Option ${result.option + 1} of ${result.options}` : 'This is the only good combination for today’s weather — add more pieces for more options.' }}
          </p>
        </section>

        <p v-if="worn" class="done">Saved to your Outfit Journal. Have a good day.</p>
        <p v-else-if="result.wornToday" class="muted center">You already logged an outfit today.</p>
        <div class="actions sticky-actions">
          <button v-if="!worn" class="dark" type="button" :disabled="busy" @click="wearIt">
            <AppIcon name="check" :size="16" />I wore this
          </button>
          <button v-if="result.options > 1" class="outline" type="button" :disabled="loading" @click="another">
            <AppIcon name="history" :size="16" />Another one
          </button>
        </div>
      </template>
    </template>
  </div>
</template>

<style scoped>
.today {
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
.today * { box-sizing: border-box; }
.kicker { margin: 0; font-size: 0.66rem; font-weight: 500; letter-spacing: 0.16rem; text-transform: uppercase; color: #7a6048; }
.kicker.light { color: #e5c99b; }

.hero {
  border-radius: 1.625rem;
  padding: 1.625rem 1.375rem;
  background: linear-gradient(135deg, #2e4b35 0%, #1b2d1e 60%, #132119 100%);
  box-shadow: 0 0.75rem 1.875rem rgba(19, 33, 25, 0.3);
  color: #f4eee4;
  display: flex;
  flex-direction: column;
  gap: 0.75rem;
}
.hero-title { margin: 0; font-family: 'Playfair Display', Georgia, serif; font-style: italic; font-weight: 600; font-size: clamp(2rem, 6vw, 3rem); line-height: 1.1; color: #fff8ec; }
.weather { display: flex; align-items: center; gap: 1rem; }
.temp { font-family: 'Playfair Display', Georgia, serif; font-size: 3.5rem; line-height: 1; color: #fff8ec; }
.weather-text { display: flex; flex-direction: column; gap: 0.2rem; }
.weather-main { font-size: 1rem; font-weight: 600; color: #fff8ec; }
.weather-sub { font-size: 0.85rem; color: rgba(244, 238, 228, 0.75); }
.place-row { display: flex; align-items: center; gap: 0.5rem; font-size: 0.875rem; color: rgba(244, 238, 228, 0.85); }
.link { padding: 0; border: 0; background: none; font: inherit; font-weight: 600; color: #e5c99b; text-decoration: underline; cursor: pointer; }
.city { display: flex; flex-wrap: wrap; gap: 0.5rem; }
.city input {
  flex: 1;
  min-width: 12rem;
  padding: 0.75rem 0.875rem;
  border: 1px solid rgba(229, 201, 155, 0.4);
  border-radius: 0.875rem;
  background: rgba(255, 248, 236, 0.08);
  font: inherit;
  font-size: 1rem;
  color: #fff8ec;
  outline: 0;
}
.city input::placeholder { color: rgba(244, 238, 228, 0.4); }
.laundry-note { display: flex; align-items: center; justify-content: space-between; gap: 0.75rem; padding: 0.75rem 1rem; border-radius: 1rem; background: rgba(83, 104, 120, 0.12); color: #3d5566; font-size: 0.875rem; }
.dark-link { color: #1b2d1e; }
.gold { min-height: 2.875rem; padding: 0 1.25rem; border: 0; border-radius: 999px; background: #e5c99b; color: #1b2d1e; font: inherit; font-weight: 600; font-size: 0.78rem; letter-spacing: 0.1rem; text-transform: uppercase; cursor: pointer; }

.outfit { display: grid; grid-template-columns: repeat(auto-fit, minmax(9rem, 1fr)); gap: 0.875rem; animation: rise 0.35s ease both; }
@keyframes rise { from { opacity: 0; transform: translateY(0.625rem); } to { opacity: 1; transform: none; } }
.piece { display: flex; flex-direction: column; gap: 0.35rem; padding: 0.75rem; border-radius: 1.25rem; background: rgba(251, 248, 243, 0.95); border: 1px solid #fff; box-shadow: 0 0.375rem 1.125rem rgba(58, 46, 28, 0.07); }
.role { font-size: 0.66rem; font-weight: 600; letter-spacing: 0.1rem; text-transform: uppercase; color: #a9823f; }
.name { font-family: 'Playfair Display', Georgia, serif; font-weight: 600; font-size: 1rem; line-height: 1.25; color: #1b2d1e; }

.panel { border-radius: 1.25rem; padding: 1rem; background: rgba(251, 248, 243, 0.92); border: 1px solid #fff; box-shadow: 0 0.375rem 1.125rem rgba(58, 46, 28, 0.07); display: flex; flex-direction: column; gap: 0.625rem; }
.label { margin: 0; font-size: 0.69rem; font-weight: 600; letter-spacing: 0.1rem; text-transform: uppercase; color: #7a6048; }
.muted { margin: 0; font-size: 0.85rem; line-height: 1.5; color: #968a7a; }
.small { font-size: 0.75rem; }
.center { text-align: center; }
.reasons { margin: 0; padding-left: 1.125rem; display: flex; flex-direction: column; gap: 0.25rem; font-size: 0.875rem; line-height: 1.45; }

.actions { display: flex; flex-wrap: wrap; gap: 0.625rem; }
/* pe telefon „I wore this” / „Another one” stau fixe jos, mereu la îndemână */
@media (max-width: 820px) {
  .sticky-actions {
    position: sticky;
    bottom: 0;
    z-index: 20;
    flex-wrap: nowrap;
    margin: 0 -1.25rem -3.75rem;
    padding: 0.75rem 1.25rem calc(0.75rem + env(safe-area-inset-bottom));
    background: linear-gradient(180deg, rgba(244, 238, 228, 0) 0%, rgba(244, 238, 228, 0.96) 22%, #f4eee4 100%);
  }
  .sticky-actions .dark, .sticky-actions .outline { min-width: 0; }
  .sticky-actions .outline { background: #fbf8f3; }
}
.dark, .outline {
  flex: 1;
  min-width: 10rem;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 0.5rem;
  min-height: 3.25rem;
  padding: 0 1.125rem;
  border-radius: 1rem;
  font: inherit;
  font-weight: 600;
  font-size: 0.78rem;
  letter-spacing: 0.1rem;
  text-transform: uppercase;
  cursor: pointer;
  text-decoration: none;
}
.dark { border: 0; background: linear-gradient(180deg, #2e4733, #1b2d1e); color: #f4eee4; }
.as-link { flex: none; align-self: flex-start; }
.outline { border: 1px solid rgba(27, 45, 30, 0.2); background: transparent; color: #1b2d1e; }
.dark:disabled, .outline:disabled { opacity: 0.6; cursor: default; }
.error { margin: 0; padding: 0.75rem 0.875rem; border-left: 3px solid #9a3426; border-radius: 0.625rem; background: rgba(154, 52, 38, 0.08); color: #9a3426; font-size: 0.875rem; }
.done { margin: 0; padding: 0.75rem 0.875rem; border-left: 3px solid #2e6b3f; border-radius: 0.625rem; background: rgba(46, 107, 63, 0.1); color: #2e6b3f; font-weight: 500; font-size: 0.875rem; }
.spin { width: 1.75rem; height: 1.75rem; margin: 1.875rem auto; border-radius: 50%; border: 3px solid rgba(27, 45, 30, 0.15); border-top-color: #1b2d1e; animation: spin 0.8s linear infinite; }
@keyframes spin { to { transform: rotate(360deg); } }

@media (min-width: 821px) {
  /* pe PC folosim lățimea ecranului (fără benzi goale mari pe laterale) */
  .today { max-width: 84rem; padding: 2rem 3.5rem 3.75rem; gap: 1.25rem; }
  /* cele 4 piese pe un singur rând, cu poze de mărime normală */
  .outfit { grid-template-columns: repeat(4, minmax(0, 1fr)); }
  .hero { padding: 2.5rem; }
  .actions > * { flex: none; }
}

</style>
