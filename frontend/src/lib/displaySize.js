// "Display size" (doar pe PC): cât de mari apar paginile cu text și formulare (Tips, My Wardrobe, AI Stylist…).
// Fiecare monitor e altfel (rezoluție, scalarea din Windows), așa că utilizatorul alege din Account:
//   Compact 70% · Default 80% · Large 100% (mărimea originală a design-ului).
// Alegerea se ține minte în browser (localStorage), pe fiecare calculator separat.
import { computed, ref, watch } from 'vue'

export const DISPLAY_SIZES = [
  { value: 'compact', label: 'Compact', zoom: 0.7 },
  { value: 'default', label: 'Default', zoom: 0.8 },
  { value: 'large', label: 'Large', zoom: 1 }
]

const KEY = 'rf-display-size'

function read() {
  try {
    const v = localStorage.getItem(KEY)
    return DISPLAY_SIZES.some((s) => s.value === v) ? v : 'default'
  } catch {
    return 'default'
  }
}

export const displaySize = ref(read())

watch(displaySize, (v) => {
  try {
    localStorage.setItem(KEY, v)
  } catch {
    /* browser fără localStorage: alegerea ține doar până la refresh */
  }
})

export const displayZoom = computed(() => DISPLAY_SIZES.find((s) => s.value === displaySize.value)?.zoom ?? 0.8)

/**
 * Paginile care se micșorează. Catalog, Rules și Color Theory NU sunt aici: ele se adaptează deja singure
 * la lățimea ecranului (unități vw), iar meniul de sus la fel.
 */
export const ZOOMED_PAGES = ['/today', '/tips', '/wardrobe', '/ai-stylist', '/stylist', '/account', '/buy-check', '/wishlist', '/insights', '/recreate', '/privacy']
