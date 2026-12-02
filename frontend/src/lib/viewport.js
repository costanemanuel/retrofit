// PC sau telefon? Site-ul are două interfețe:
//  - PC (ecran lat, peste 820px): interfața clasică RetroFit
//  - telefon: interfața identică cu aplicația mobilă
// isDesktop se actualizează singur când se redimensionează fereastra.
import { ref } from 'vue'

const query = typeof window !== 'undefined' ? window.matchMedia('(min-width: 821px)') : null

export const isDesktop = ref(query ? query.matches : true)

query?.addEventListener('change', (e) => {
  isDesktop.value = e.matches
})
