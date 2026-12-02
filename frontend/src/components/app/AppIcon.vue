<script setup>
// Iconițele aplicației (aceleași PNG-uri ca în aplicația mobilă).
// Pe telefon React Native le recolorează cu tintColor; pe web folosim fișierul ca "mască" CSS:
// forma vine din PNG, culoarea din background-color. Un singur fișier, orice culoare.
import { computed } from 'vue'
import { iconUrl } from '@/lib/assets'

const props = defineProps({
  name: { type: String, required: true },
  size: { type: Number, default: 22 },
  color: { type: String, default: 'currentColor' }
})

const style = computed(() => {
  const url = `url("${iconUrl(props.name)}")`
  return {
    width: `${props.size}px`,
    height: `${props.size}px`,
    backgroundColor: props.color,
    WebkitMaskImage: url,
    maskImage: url
  }
})
</script>

<template>
  <span class="icon" :style="style" aria-hidden="true"></span>
</template>

<style scoped>
.icon {
  display: inline-block;
  flex-shrink: 0;
  -webkit-mask-size: contain;
  mask-size: contain;
  -webkit-mask-repeat: no-repeat;
  mask-repeat: no-repeat;
  -webkit-mask-position: center;
  mask-position: center;
}
</style>
