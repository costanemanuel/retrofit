<script setup>
// Pe telefon: "Take a photo" sau "Choose from gallery", ca în aplicație (vezi lib/photo.js).
import AppIcon from './AppIcon.vue'
import { openFilePicker, photoSheet } from '@/lib/photo'

function pick(capture) {
  const resolve = photoSheet.resolve
  photoSheet.open = false
  photoSheet.resolve = null
  // openFilePicker trebuie chemat direct din click (altfel browserul blochează fereastra)
  openFilePicker({ capture, multiple: photoSheet.multiple && !capture }).then(resolve)
}

function cancel() {
  const resolve = photoSheet.resolve
  photoSheet.open = false
  photoSheet.resolve = null
  resolve?.(null)
}
</script>

<template>
  <Transition name="sheet">
    <div v-if="photoSheet.open" class="overlay" @click.self="cancel">
      <div class="sheet glass-card">
        <p class="kicker">Photo of the piece</p>
        <p class="hint">Take a clear photo of the piece on a plain background.</p>
        <button class="link-row" type="button" @click="pick(true)">
          <AppIcon name="camera" :size="20" /><span class="label">Take a photo</span>
        </button>
        <button class="link-row" type="button" @click="pick(false)">
          <AppIcon name="image" :size="20" /><span class="label">{{ photoSheet.multiple ? 'Choose from gallery (several)' : 'Choose from gallery' }}</span>
        </button>
        <button class="btn btn-secondary block" type="button" @click="cancel">Cancel</button>
      </div>
    </div>
  </Transition>
</template>

<style scoped>
.overlay {
  position: fixed;
  inset: 0;
  z-index: 200;
  display: flex;
  align-items: flex-end;
  justify-content: center;
  padding: 12px;
  background: rgba(19, 33, 24, 0.35);
}
.sheet { width: 100%; max-width: 460px; display: flex; flex-direction: column; gap: 10px; padding-bottom: calc(18px + env(safe-area-inset-bottom)); }
.sheet-enter-active, .sheet-leave-active { transition: opacity 0.2s; }
.sheet-enter-active .sheet, .sheet-leave-active .sheet { transition: transform 0.25s ease; }
.sheet-enter-from, .sheet-leave-to { opacity: 0; }
.sheet-enter-from .sheet, .sheet-leave-to .sheet { transform: translateY(30px); }
</style>
