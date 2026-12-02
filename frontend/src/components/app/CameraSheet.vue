<script setup>
// Pe PC: fereastra cu camera web, pentru "Take a photo" (vezi takePhoto() din lib/photo.js).
// Browserul cere voie să folosească camera; merge pe localhost și pe https (Vercel).
// Dacă nu există cameră sau nu dai voie, poți alege o poză din calculator.
import { nextTick, onBeforeUnmount, ref, watch } from 'vue'
import AppIcon from './AppIcon.vue'
import { cameraSheet, captureFrame, openFilePicker } from '@/lib/photo'

const video = ref(null)
const error = ref('')
const ready = ref(false)
let stream = null

async function startCamera() {
  error.value = ''
  ready.value = false
  try {
    stream = await navigator.mediaDevices.getUserMedia({
      video: { facingMode: 'environment', width: { ideal: 1600 }, height: { ideal: 1200 } },
      audio: false
    })
    await nextTick()
    video.value.srcObject = stream
    await video.value.play()
    ready.value = true
  } catch (e) {
    error.value =
      e?.name === 'NotAllowedError'
        ? 'Camera access was blocked. Allow it from the camera icon in the address bar, or choose a photo instead.'
        : 'No camera was found on this computer. You can choose a photo instead.'
  }
}

function stopCamera() {
  stream?.getTracks().forEach((t) => t.stop())
  stream = null
  ready.value = false
}

function finish(value) {
  const resolve = cameraSheet.resolve
  cameraSheet.open = false
  cameraSheet.resolve = null
  stopCamera()
  resolve?.(value)
}

async function capture() {
  if (!ready.value) return
  finish(await captureFrame(video.value))
}

function chooseInstead() {
  const resolve = cameraSheet.resolve
  cameraSheet.resolve = null
  cameraSheet.open = false
  stopCamera()
  // fereastra de fișiere trebuie deschisă direct din click
  openFilePicker().then((p) => resolve?.(p))
}

watch(() => cameraSheet.open, (open) => (open ? startCamera() : stopCamera()))
onBeforeUnmount(stopCamera)
</script>

<template>
  <Transition name="cam">
    <div v-if="cameraSheet.open" class="overlay" @click.self="finish(null)">
      <div class="box">
        <p class="kicker">Take a photo</p>
        <div class="frame">
          <video ref="video" playsinline muted></video>
          <div v-if="!ready && !error" class="wait"><span class="spin"></span></div>
          <p v-if="error" class="err">{{ error }}</p>
        </div>
        <p class="hint">Hold the piece in front of the camera, on a plain background.</p>
        <div class="row">
          <button class="shoot" type="button" :disabled="!ready" @click="capture">
            <AppIcon name="camera" :size="18" />Capture
          </button>
          <button class="ghost" type="button" @click="chooseInstead">
            <AppIcon name="image" :size="18" />Choose a photo
          </button>
          <button class="ghost" type="button" @click="finish(null)">Cancel</button>
        </div>
      </div>
    </div>
  </Transition>
</template>

<style scoped>
.overlay {
  position: fixed;
  inset: 0;
  z-index: 210;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 20px;
  background: rgba(19, 33, 24, 0.55);
}
.box {
  width: 100%;
  max-width: 720px;
  display: flex;
  flex-direction: column;
  gap: 12px;
  padding: 20px;
  border-radius: 24px;
  background: #fbf8f3;
  box-shadow: 0 20px 50px rgba(0, 0, 0, 0.3);
  font-family: 'Inter', system-ui, sans-serif;
  color: #4a4033;
}
.kicker { margin: 0; font-size: 11px; font-weight: 600; letter-spacing: 2.4px; text-transform: uppercase; color: #7a6048; }
.frame { position: relative; aspect-ratio: 4 / 3; border-radius: 16px; overflow: hidden; background: #1b2d1e; }
.frame video { width: 100%; height: 100%; object-fit: cover; display: block; }
.wait { position: absolute; inset: 0; display: grid; place-items: center; }
.spin { width: 32px; height: 32px; border-radius: 50%; border: 3px solid rgba(229, 201, 155, 0.3); border-top-color: #e5c99b; animation: spin 0.8s linear infinite; }
@keyframes spin { to { transform: rotate(360deg); } }
.err { position: absolute; inset: 0; margin: 0; display: grid; place-items: center; padding: 24px; text-align: center; color: #fff8ec; font-size: 14.5px; line-height: 1.5; }
.hint { margin: 0; font-size: 13.5px; color: #968a7a; }
.row { display: flex; flex-wrap: wrap; gap: 10px; }
.shoot, .ghost {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  min-height: 48px;
  padding: 0 20px;
  border-radius: 14px;
  font: inherit;
  font-weight: 600;
  font-size: 12.5px;
  letter-spacing: 1.5px;
  text-transform: uppercase;
  cursor: pointer;
}
.shoot { flex: 1; border: 0; background: linear-gradient(180deg, #2e4733, #1b2d1e); color: #f4eee4; }
.shoot:disabled { opacity: 0.5; cursor: default; }
.ghost { border: 1px solid rgba(27, 45, 30, 0.2); background: transparent; color: #1b2d1e; }
.cam-enter-active, .cam-leave-active { transition: opacity 0.2s; }
.cam-enter-from, .cam-leave-to { opacity: 0; }
</style>
