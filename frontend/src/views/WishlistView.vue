<script setup>
// Wishlist — piesele salvate din "Should I buy it?", cu prețul și verdictul primit.
// "I bought it" → POST /api/wishlist/{id}/bought: piesa (cu poză) trece în garderobă și dispare de aici.
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import AppIcon from '@/components/app/AppIcon.vue'
import GarmentTile from '@/components/app/GarmentTile.vue'
import { wishlistApi } from '@/api'
import { API_BASE } from '@/api/http'
import { garmentIcon, parseColors } from '@/lib/wardrobe'

const router = useRouter()
const items = ref(null)
const error = ref('')
const busyId = ref(null)
const notice = ref('')

const photo = (w) => (w.hasPhoto ? `${API_BASE}/api/wishlist/${w.id}/photo` : null)
const verdictLabel = { BUY: 'Buy it', THINK: 'Think twice', SKIP: 'Skip it' }
const money = (n) => Number(n).toLocaleString(undefined, { maximumFractionDigits: 2 })

onMounted(async () => {
  try {
    items.value = await wishlistApi.list()
  } catch (e) {
    error.value = e.message || 'Could not load your wishlist.'
    items.value = []
  }
})

async function bought(w) {
  busyId.value = w.id
  error.value = ''
  try {
    await wishlistApi.bought(w.id)
    items.value = items.value.filter((x) => x.id !== w.id)
    notice.value = `“${w.name}” moved to your wardrobe.`
  } catch (e) {
    error.value = e.message || 'Could not move it to your wardrobe.'
  } finally {
    busyId.value = null
  }
}

async function remove(w) {
  busyId.value = w.id
  error.value = ''
  try {
    await wishlistApi.remove(w.id)
    items.value = items.value.filter((x) => x.id !== w.id)
  } catch (e) {
    error.value = e.message || 'Could not remove it.'
  } finally {
    busyId.value = null
  }
}
</script>

<template>
  <div class="wish">
    <header class="head">
      <div>
        <p class="kicker">Thinking about it</p>
        <h1 class="title">Wishlist</h1>
      </div>
      <button class="dark" type="button" @click="router.push('/buy-check')">
        <AppIcon name="camera" :size="16" />Check a piece
      </button>
    </header>

    <p v-if="error" class="error">{{ error }}</p>
    <p v-if="notice" class="done">{{ notice }}</p>
    <div v-if="!items" class="spin"></div>

    <div v-else-if="items.length" class="list">
      <article v-for="w in items" :key="w.id" :class="['card', (w.verdict || '').toLowerCase()]">
        <div class="photo">
          <GarmentTile :icon="garmentIcon(w.category, w.fit, w.name)" :swatches="parseColors(w.color)" :photo="photo(w)" />
        </div>
        <div class="info">
          <span class="name">{{ w.name }}</span>
          <span class="meta">{{ w.category }} · {{ w.fabric }}</span>
          <div class="row">
            <span v-if="w.verdict" class="badge">{{ verdictLabel[w.verdict] }} · {{ w.score }}</span>
            <span v-if="w.price" class="price">{{ money(w.price) }} lei</span>
          </div>
        </div>
        <div class="actions">
          <button class="dark small" type="button" :disabled="busyId === w.id" @click="bought(w)">I bought it</button>
          <button class="outline small" type="button" :disabled="busyId === w.id" @click="remove(w)">Remove</button>
        </div>
      </article>
    </div>

    <div v-else class="empty">
      <AppIcon name="heart" :size="40" color="#968a7a" />
      <h2>Nothing saved yet</h2>
      <p>When you check a piece in a shop, save it here to decide later.</p>
    </div>
  </div>
</template>

<style scoped>
.wish {
  max-width: 61.25rem;
  margin: 0 auto;
  padding: 0.75rem 1.25rem 3.75rem;
  display: flex;
  flex-direction: column;
  gap: 1rem;
  font-family: 'Inter', system-ui, sans-serif;
  color: #4a4033;
  box-sizing: border-box;
}
.wish * { box-sizing: border-box; }
.head { display: flex; align-items: flex-end; justify-content: space-between; gap: 0.75rem; flex-wrap: wrap; }
.kicker { margin: 0; font-size: 0.6562rem; font-weight: 500; letter-spacing: 0.1625rem; text-transform: uppercase; color: #7a6048; }
.title { margin: 0.25rem 0 0; font-family: 'Playfair Display', Georgia, serif; font-style: italic; font-weight: 600; font-size: 2.375rem; color: #1b2d1e; }
.list { display: grid; grid-template-columns: 1fr; gap: 0.875rem; }
.card {
  --accent: #968a7a;
  display: grid;
  grid-template-columns: 6rem 1fr;
  gap: 0.875rem;
  padding: 0.875rem;
  border-radius: 1.25rem;
  background: rgba(251, 248, 243, 0.95);
  border: 0.0625rem solid #fff;
  border-left: 0.25rem solid var(--accent);
  box-shadow: 0 0.375rem 1.125rem rgba(58, 46, 28, 0.08);
}
.card.buy { --accent: #2e6b3f; }
.card.think { --accent: #a9823f; }
.card.skip { --accent: #9a3426; }
.photo { width: 6rem; }
.info { display: flex; flex-direction: column; gap: 0.25rem; justify-content: center; min-width: 0; }
.name { font-family: 'Playfair Display', Georgia, serif; font-weight: 600; font-size: 1.125rem; color: #1b2d1e; }
.meta { font-size: 0.7812rem; color: #968a7a; }
.row { display: flex; align-items: center; gap: 0.625rem; flex-wrap: wrap; margin-top: 0.25rem; }
.badge { padding: 0.25rem 0.625rem; border-radius: 62.4375rem; background: var(--accent); color: #fff; font-size: 0.6875rem; font-weight: 600; letter-spacing: 0.0625rem; text-transform: uppercase; }
.price { font-family: 'Playfair Display', Georgia, serif; font-weight: 600; font-size: 1rem; color: #1b2d1e; }
.actions { grid-column: 1 / -1; display: flex; gap: 0.5rem; }
.dark, .outline {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 0.5rem;
  min-height: 2.875rem;
  padding: 0 1.125rem;
  border-radius: 0.875rem;
  font: inherit;
  font-weight: 600;
  font-size: 0.75rem;
  letter-spacing: 0.0875rem;
  text-transform: uppercase;
  cursor: pointer;
}
.small { flex: 1; }
.dark { border: 0; background: linear-gradient(180deg, #2e4733, #1b2d1e); color: #f4eee4; }
.outline { border: 0.0625rem solid rgba(27, 45, 30, 0.2); background: transparent; color: #1b2d1e; }
.dark:disabled, .outline:disabled { opacity: 0.6; cursor: default; }
.empty { display: flex; flex-direction: column; align-items: center; gap: 0.5rem; padding: 3.125rem 1.25rem; text-align: center; }
.empty h2 { margin: 0; font-family: 'Playfair Display', Georgia, serif; font-style: italic; font-weight: 400; font-size: 1.5rem; color: #1b2d1e; }
.empty p { margin: 0; font-size: 0.875rem; color: #968a7a; }
.error { margin: 0; padding: 0.75rem 0.875rem; border-left: 0.1875rem solid #9a3426; border-radius: 0.625rem; background: rgba(154, 52, 38, 0.08); color: #9a3426; font-size: 0.875rem; }
.done { margin: 0; padding: 0.75rem 0.875rem; border-left: 0.1875rem solid #2e6b3f; border-radius: 0.625rem; background: rgba(46, 107, 63, 0.1); color: #2e6b3f; font-weight: 500; font-size: 0.875rem; }
.spin { width: 1.75rem; height: 1.75rem; margin: 1.875rem auto; border-radius: 50%; border: 0.1875rem solid rgba(27, 45, 30, 0.15); border-top-color: #1b2d1e; animation: spin 0.8s linear infinite; }
@keyframes spin { to { transform: rotate(360deg); } }

@media (min-width: 821px) {
  .wish { max-width: 110rem; padding: 2rem 3.5rem 3.75rem; }
  .title { font-size: 3rem; }
  .list { grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 1.125rem; }
}

@media (min-width: 1300px) {
  .list { grid-template-columns: repeat(3, minmax(0, 1fr)); }
}
</style>
