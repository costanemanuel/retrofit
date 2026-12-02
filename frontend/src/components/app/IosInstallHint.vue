<script setup>
// Pe iPhone nu există APK: aplicația se instalează din Safari cu Share → Add to Home Screen.
// Cardul ăsta apare doar pe iPhone / iPad, doar în browser (nu când RetroFIT e deja instalată)
// și dispare pentru totdeauna după ce apeși X.
import { computed, onMounted, ref } from 'vue'

const props = defineProps({
  withTabbar: { type: Boolean, default: false } // stă deasupra barei de jos, când există
})

const KEY = 'rf-ios-hint-dismissed'
const show = ref(false)

onMounted(() => {
  const ua = navigator.userAgent || ''
  const isIos = /iPhone|iPad|iPod/.test(ua) || (ua.includes('Macintosh') && navigator.maxTouchPoints > 1)
  const installed = window.navigator.standalone === true || window.matchMedia?.('(display-mode: standalone)').matches
  let dismissed = false
  try { dismissed = localStorage.getItem(KEY) === '1' } catch { /* mod privat */ }
  // puțină pauză, ca să nu sară în ochi chiar la prima secundă
  if (isIos && !installed && !dismissed) setTimeout(() => (show.value = true), 1500)
})

function close() {
  show.value = false
  try { localStorage.setItem(KEY, '1') } catch { /* mod privat */ }
}

const bottom = computed(() => (props.withTabbar ? 'calc(max(env(safe-area-inset-bottom), 10px) + 76px)' : 'calc(env(safe-area-inset-bottom) + 14px)'))
</script>

<template>
  <Transition name="ios-hint">
    <div v-if="show" class="ios-hint" :style="{ bottom }" role="dialog" aria-label="Install RetroFIT">
      <img class="ios-hint-icon" src="/icons/icon-192.png" alt="" />
      <div class="ios-hint-text">
        <span class="ios-hint-title">Install RetroFIT on your iPhone</span>
        <span class="ios-hint-sub">
          Tap
          <svg class="share" viewBox="0 0 24 24" aria-label="Share">
            <path d="M12 3v12M12 3l-4 4M12 3l4 4" />
            <path d="M8 10H6a1 1 0 0 0-1 1v9a1 1 0 0 0 1 1h12a1 1 0 0 0 1-1v-9a1 1 0 0 0-1-1h-2" />
          </svg>
          <b>Share</b>, then <b>Add to Home Screen</b>.
        </span>
      </div>
      <button class="ios-hint-close" type="button" aria-label="Close" @click="close">×</button>
    </div>
  </Transition>
</template>

<style scoped>
.ios-hint {
  position: fixed;
  left: 12px;
  right: 12px;
  z-index: 70;
  max-width: 520px;
  margin: 0 auto;
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px 10px 12px 12px;
  border-radius: 20px;
  background: #fbf8f3;
  border: 1px solid #fff;
  box-shadow: 0 12px 30px rgba(20, 14, 6, 0.22);
  font-family: 'Inter', system-ui, sans-serif;
}
.ios-hint-icon { width: 44px; height: 44px; flex-shrink: 0; border-radius: 11px; }
.ios-hint-text { flex: 1; min-width: 0; display: flex; flex-direction: column; gap: 2px; }
.ios-hint-title { font-family: 'Playfair Display', Georgia, serif; font-weight: 600; font-size: 15.5px; color: #1b2d1e; }
.ios-hint-sub { font-size: 13px; line-height: 1.4; color: #4a4033; }
.ios-hint-sub b { font-weight: 600; color: #1b2d1e; }
.share { width: 16px; height: 16px; vertical-align: -3px; fill: none; stroke: #2f6fd6; stroke-width: 2; stroke-linecap: round; stroke-linejoin: round; }
.ios-hint-close { width: 34px; height: 34px; flex-shrink: 0; border: 0; border-radius: 50%; background: transparent; color: #968a7a; font-size: 24px; line-height: 1; cursor: pointer; }
.ios-hint-enter-active, .ios-hint-leave-active { transition: opacity 0.25s ease, transform 0.25s ease; }
.ios-hint-enter-from, .ios-hint-leave-to { opacity: 0; transform: translateY(16px); }
</style>
