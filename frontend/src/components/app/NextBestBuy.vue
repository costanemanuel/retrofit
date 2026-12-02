<script setup>
// „Your next best buy”: piesele pe care nu le ai și care ar aduce cele mai multe ținute noi (GET /api/buy-check/next-best).
// „Check it” o trimite la „Should I buy it?” pentru analiza completă (fără poză).
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import GarmentTile from './GarmentTile.vue'
import { buyCheckApi } from '@/api'
import { sendToBuyCheck } from '@/lib/buyCheckDraft'
import { garmentIcon, outfitsText } from '@/lib/wardrobe'

// onCheck: când componenta e chiar pe pagina Should I buy it?, analiza pornește direct (fără navigare)
const props = defineProps({ limit: { type: Number, default: 5 }, onCheck: { type: Function, default: null } })
const router = useRouter()
const items = ref(null)
const error = ref('')

onMounted(async () => {
  try {
    items.value = (await buyCheckApi.nextBest()).slice(0, props.limit)
  } catch (e) {
    error.value = e.message || 'Could not load suggestions.'
  }
})

function check(n) {
  if (props.onCheck) return props.onCheck(n.piece)
  sendToBuyCheck(n.piece)
  router.push('/buy-check')
}

</script>

<template>
  <section class="nbb">
    <p class="label">Your next best buy</p>
    <p class="muted">If you buy one thing this month — these add the most to the wardrobe you already have.</p>
    <p v-if="error" class="muted">{{ error }}</p>
    <div v-else-if="!items" class="spin"></div>
    <p v-else-if="!items.length" class="muted">Your wardrobe already covers the essentials. Nicely done.</p>
    <div v-else class="list">
      <article v-for="(n, i) in items" :key="n.label" :class="['item', { first: i === 0 }]">
        <GarmentTile :icon="garmentIcon(n.piece.category, n.piece.fit, n.label)" :swatches="[{ name: n.colour, hex: n.hex }]" size="sm" />
        <div class="info">
          <span class="name">{{ n.label }} in {{ n.colour }}</span>
          <span class="meta">{{ outfitsText(n.newOutfits) }} · goes with {{ n.matches }} pieces</span>
          <span class="why">{{ n.reasons[0] }}</span>
        </div>
        <button class="check" type="button" @click="check(n)">Check it</button>
      </article>
    </div>
  </section>
</template>

<style scoped>
.nbb { border-radius: 1.25rem; padding: 1rem; background: rgba(251, 248, 243, 0.92); border: 1px solid #fff; border-left: 4px solid #a9823f; box-shadow: 0 0.375rem 1.125rem rgba(58, 46, 28, 0.07); display: flex; flex-direction: column; gap: 0.625rem; font-family: 'Inter', system-ui, sans-serif; color: #4a4033; }
.label { margin: 0; font-size: 0.69rem; font-weight: 600; letter-spacing: 0.1rem; text-transform: uppercase; color: #7a6048; }
.muted { margin: 0; font-size: 0.85rem; line-height: 1.5; color: #968a7a; }
.list { display: flex; flex-direction: column; gap: 0.5rem; }
.item { display: grid; grid-template-columns: 3.5rem 1fr auto; gap: 0.75rem; align-items: center; padding: 0.5rem; border-radius: 0.875rem; background: #fff; }
.item.first { outline: 2px solid #a9823f; }
.info { display: flex; flex-direction: column; gap: 0.1rem; min-width: 0; }
.name { font-family: 'Playfair Display', Georgia, serif; font-weight: 600; font-size: 1rem; color: #1b2d1e; }
.meta { font-size: 0.75rem; font-weight: 600; color: #a9823f; }
.why { font-size: 0.75rem; color: #968a7a; }
.check { min-height: 2.25rem; padding: 0 0.875rem; border: 1px solid rgba(27, 45, 30, 0.2); border-radius: 0.75rem; background: transparent; font: inherit; font-size: 0.7rem; font-weight: 600; letter-spacing: 0.08rem; text-transform: uppercase; color: #1b2d1e; cursor: pointer; white-space: nowrap; }
.spin { width: 1.5rem; height: 1.5rem; margin: 0.75rem auto; border-radius: 50%; border: 3px solid rgba(27, 45, 30, 0.15); border-top-color: #1b2d1e; animation: spin 0.8s linear infinite; }
@keyframes spin { to { transform: rotate(360deg); } }
</style>
