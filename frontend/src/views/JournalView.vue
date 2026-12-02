<script setup>
// Outfit Journal — GET /api/outfits: ce ai purtat, fiecare ținută legată de piese din garderobă.
// Stilistul AI citește și el jurnalul, deci știe ce ai purtat recent. Ștergere: DELETE /api/outfits/{id}.
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import AppIcon from '@/components/app/AppIcon.vue'
import GarmentTile from '@/components/app/GarmentTile.vue'
import { outfitsApi } from '@/api'
import { alertDialog, confirmDialog } from '@/lib/dialog'
import { photoUrl } from '@/lib/photo'
import { itemColor, itemDetails, itemIcon, itemName, parseColors } from '@/lib/wardrobe'

const router = useRouter()
const logs = ref(null)
const error = ref('')

function formatDate(iso) {
  if (!iso) return ''
  return new Date(`${iso}T12:00:00`).toLocaleDateString(undefined, { weekday: 'short', day: 'numeric', month: 'long' })
}

onMounted(async () => {
  try {
    const list = await outfitsApi.list()
    logs.value = [...list].sort((a, b) => (b.wornDate ?? '').localeCompare(a.wornDate ?? '') || b.id - a.id)
  } catch (e) {
    error.value = e.message || 'Could not load the journal.'
    logs.value = []
  }
})

async function remove(log) {
  if (!(await confirmDialog({ title: 'Delete this outfit?', message: log.title || formatDate(log.wornDate), confirmLabel: 'Delete', danger: true }))) return
  try {
    await outfitsApi.remove(log.id)
    logs.value = logs.value.filter((x) => x.id !== log.id)
  } catch (e) {
    alertDialog({ title: 'Could not delete', message: e.message || 'Try again.' })
  }
}
</script>

<template>
  <div class="screen">
    <div v-if="!logs" class="spinner"></div>
    <template v-else>
      <section class="green-card hero">
        <div>
          <p class="kicker light">What you wore</p>
          <h2 class="hero-title">Outfit Journal</h2>
          <p class="on-green-soft hero-meta">
            {{ logs.length }} {{ logs.length === 1 ? 'outfit' : 'outfits' }} logged · the stylist learns from them
          </p>
        </div>
        <button class="gold-btn" type="button" @click="router.push('/journal/new')">
          <AppIcon name="plus" :size="17" />Log today's outfit
        </button>
      </section>
      <p v-if="error" class="error-text">{{ error }}</p>

      <div v-if="logs.length" class="logs">
        <article v-for="log in logs" :key="log.id" class="glass-card log">
          <div class="log-head">
            <div class="log-heading">
              <span class="log-date">{{ formatDate(log.wornDate) }}</span>
              <h3 class="log-title">{{ log.title || 'Outfit' }}</h3>
            </div>
            <span v-if="log.occasion" class="occasion">{{ log.occasion.split(' / ')[0] }}</span>
            <button class="icon-btn small" type="button" aria-label="Delete" @click="remove(log)">
              <AppIcon name="trash" :size="16" color="var(--danger)" />
            </button>
          </div>
          <div class="pieces">
            <div v-for="i in log.items" :key="i.id" class="piece">
              <GarmentTile :icon="itemIcon(i)" :swatches="parseColors(itemColor(i)).slice(0, 1)" size="sm" :photo="photoUrl(i)" />
              <span class="piece-name">{{ itemName(i) }}</span>
              <span v-if="itemDetails(i)" class="piece-details">{{ itemDetails(i) }}</span>
            </div>
          </div>
          <p v-if="log.notes" class="notes">{{ log.notes }}</p>
        </article>
      </div>

      <div v-else class="empty">
        <AppIcon name="calendar" :size="40" color="var(--muted)" />
        <h3 class="title-md">No outfits yet</h3>
        <p class="hint">Log what you wear and see which pieces earn their place in your wardrobe.</p>
      </div>
    </template>
  </div>
</template>

<style scoped>
.hero-title { margin: 6px 0 0; font-family: var(--serif); font-style: italic; font-weight: 600; font-size: 32px; line-height: 1.25; color: #fff8ec; }
.hero-meta { margin: 0; font-size: 13.5px; }
.hero .gold-btn { margin-top: 16px; width: 100%; }
.logs { display: flex; flex-direction: column; gap: 14px; }
.log { display: flex; flex-direction: column; gap: 12px; }
.log-head { display: flex; align-items: flex-start; gap: 10px; }
.log-heading { flex: 1; min-width: 0; display: flex; flex-direction: column; gap: 3px; }
.log-date { font-weight: 600; font-size: 10.5px; letter-spacing: 1.8px; color: #7a6048; text-transform: uppercase; }
.log-title { margin: 0; font-family: var(--serif); font-style: italic; font-weight: 600; font-size: 21px; color: var(--ink); white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.occasion { max-width: 140px; padding: 6px 12px; border-radius: 999px; background: var(--ink); color: var(--gold-light); font-weight: 500; font-size: 11.5px; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.icon-btn.small { width: 32px; height: 32px; }
.pieces { display: flex; flex-wrap: wrap; gap: 10px; }
.piece { width: 64px; display: flex; flex-direction: column; gap: 4px; text-align: center; }
.piece-name { font-size: 10.5px; color: var(--text); white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.piece-details { font-weight: 500; font-size: 9.5px; color: var(--gold-deep); margin-top: -3px; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.notes { margin: 0; font-family: var(--serif); font-style: italic; font-size: 15px; line-height: 1.45; color: var(--text); }
.empty { display: flex; flex-direction: column; align-items: center; gap: 10px; padding: 48px 20px; text-align: center; }

@media (min-width: 821px) {
  .hero { display: flex; align-items: center; justify-content: space-between; gap: 30px; }
  .hero .gold-btn { margin-top: 0; width: auto; }
  .hero-title { font-size: 42px; }
  .logs { display: grid; grid-template-columns: repeat(2, 1fr); gap: 20px; align-items: start; }
  .piece { width: 84px; }
}
</style>
