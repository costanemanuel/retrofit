<script setup>
// Butonul de microfon din AI Stylist: apeși → înregistrează (timer roșu) → apeși din nou → textul transcris
// (în orice limbă) e trimis părintelui prin @text, ca să apară în căsuța de chat.
import { onBeforeUnmount, ref } from 'vue'
import AppIcon from './AppIcon.vue'
import { aiApi } from '@/api'
import { MAX_SECONDS, canRecord, lastVoiceLang, record } from '@/lib/voice'

defineProps({ disabled: { type: Boolean, default: false } })
const emit = defineEmits(['text', 'error'])

const state = ref('idle') // idle | recording | working
const seconds = ref(0)
let session = null
const supported = canRecord()

async function toggle() {
  if (state.value === 'working') return
  if (state.value === 'recording') return finish()
  try {
    seconds.value = 0
    session = await record({ onTick: (s) => (seconds.value = s), onLimit: finish })
    state.value = 'recording'
  } catch (e) {
    emit('error', e?.name === 'NotAllowedError'
      ? 'Microphone access was blocked. Allow it from the icon in the address bar.'
      : 'No microphone was found.')
  }
}

async function finish() {
  if (!session || state.value !== 'recording') return
  const s = session
  session = null
  state.value = 'working'
  try {
    const audio = await s.stop()
    if (audio.seconds < 1) throw new Error('Hold on a little longer — that was under a second.')
    const res = await aiApi.transcribe(audio)
    if (res.language) lastVoiceLang.value = res.language
    emit('text', res.text)
  } catch (e) {
    emit('error', e.message || 'Could not understand the recording.')
  } finally {
    state.value = 'idle'
  }
}

onBeforeUnmount(() => session?.cancel())
const clock = (s) => `${Math.floor(s / 60)}:${String(s % 60).padStart(2, '0')}`
</script>

<template>
  <button
    v-if="supported"
    type="button"
    :class="['mic', state]"
    :disabled="disabled && state === 'idle'"
    :aria-label="state === 'recording' ? 'Stop recording' : 'Record a voice message'"
    :title="state === 'recording' ? 'Tap to stop' : 'Voice message — speak in any language'"
    @click="toggle"
  >
    <span v-if="state === 'working'" class="dots"><i></i><i></i><i></i></span>
    <template v-else-if="state === 'recording'">
      <span class="pulse"></span>
      <span class="clock">{{ clock(seconds) }} / {{ clock(MAX_SECONDS) }}</span>
    </template>
    <AppIcon v-else name="mic" :size="20" />
  </button>
</template>

<style scoped>
.mic {
  flex-shrink: 0;
  height: 40px;
  min-width: 40px;
  padding: 0 10px;
  border: 0;
  border-radius: 999px;
  background: transparent;
  color: inherit;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  cursor: pointer;
  font: inherit;
}
.mic:disabled { opacity: 0.4; cursor: default; }
.mic.recording { background: #9a3426; color: #fff; }
.mic.working { cursor: progress; }
.pulse { width: 10px; height: 10px; border-radius: 50%; background: #fff; animation: pulse 1s ease-in-out infinite; }
@keyframes pulse { 50% { opacity: 0.3; transform: scale(0.7); } }
.clock { font-size: 12px; font-weight: 600; font-variant-numeric: tabular-nums; letter-spacing: 0.5px; }
.dots { display: inline-flex; gap: 3px; }
.dots i { width: 5px; height: 5px; border-radius: 50%; background: currentColor; animation: dot 1s infinite; }
.dots i:nth-child(2) { animation-delay: 0.15s; }
.dots i:nth-child(3) { animation-delay: 0.3s; }
@keyframes dot { 50% { opacity: 0.2; } }
</style>
