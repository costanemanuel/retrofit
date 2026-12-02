<script setup>
// "Poza" unei piese: desenul ei (cămașă, pantof, geantă…) pe un fundal nuanțat cu culoarea piesei,
// plus buline mici pentru celelalte culori. Dacă piesa are o poză reală, poza umple pătratul.
// Poza cere token-ul de login, deci o descărcăm cu fetch (vezi lib/authImage.js).
import { computed, ref, watch } from 'vue'
import AppIcon from './AppIcon.vue'
import { tileColors } from '@/lib/colorUtils'
import { loadAuthImage } from '@/lib/authImage'

const props = defineProps({
  icon: { type: String, required: true },
  swatches: { type: Array, default: () => [] },
  size: { type: String, default: 'md' }, // sm | md | lg
  photo: { type: String, default: null },
  ratio: { type: Number, default: null } // lățime ÷ înălțime, dacă vrei altă formă decât pătrat
})

const colors = computed(() => tileColors(props.swatches[0]?.hex ?? '#BFB3A0'))
const src = ref(null)
const failed = ref(false)

watch(
  () => props.photo,
  (url) => {
    src.value = null
    failed.value = false
    if (!url) return
    loadAuthImage(url)
      .then((blobUrl) => { if (props.photo === url) src.value = blobUrl })
      .catch(() => { if (props.photo === url) failed.value = true })
  },
  { immediate: true }
)

const iconSize = computed(() => (props.size === 'lg' ? 88 : props.size === 'sm' ? 34 : 62))
const showPhoto = computed(() => Boolean(props.photo) && !failed.value)
</script>

<template>
  <div
    :class="['tile', size, { 'has-photo': showPhoto }]"
    :style="{ backgroundColor: colors.background, ...(ratio ? { aspectRatio: String(ratio), maxHeight: 'none' } : {}) }"
  >
    <img v-if="src" :src="src" alt="" class="photo" />
    <AppIcon v-else-if="!showPhoto" :name="icon" :size="iconSize" :color="colors.icon" />
    <div v-if="!showPhoto && swatches.length" class="dots">
      <span
        v-for="s in swatches"
        :key="s.hex + s.name"
        class="dot"
        :style="{ backgroundColor: s.hex, width: `${size === 'lg' ? 16 : size === 'sm' ? 8 : 12}px`, height: `${size === 'lg' ? 16 : size === 'sm' ? 8 : 12}px` }"
      ></span>
    </div>
  </div>
</template>

<style scoped>
.tile {
  position: relative;
  aspect-ratio: 1;
  border-radius: 18px;
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
  width: 100%;
}
.tile.lg { aspect-ratio: 1.6; border-radius: 22px; }
.tile.lg.has-photo { aspect-ratio: 1; max-height: 520px; }
.tile.sm { border-radius: 14px; }
.photo {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  /* contain = poza întreagă, fără să fie tăiată (o haină lungă pe un card lat nu-și mai pierde capetele);
     spațiul rămas e alb, ca fundalul majorității pozelor de produs */
  object-fit: contain;
  animation: show 0.25s ease both;
}
.tile.has-photo { background: #fff !important; }
@keyframes show { from { opacity: 0; } to { opacity: 1; } }
.dots { position: absolute; left: 10px; bottom: 10px; display: flex; gap: 4px; }
.sm .dots { left: 6px; bottom: 6px; }
.dot { display: inline-block; border-radius: 50%; border: 1px solid rgba(0, 0, 0, 0.12); }
</style>
