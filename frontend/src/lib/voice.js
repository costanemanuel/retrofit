// Vocea în AI Stylist:
//  - record(): înregistrează de la microfon. Browserele dau formate diferite (Chrome webm, Safari mp4…), așa că la final
//    decodăm sunetul și îl transformăm în WAV mono 16 kHz — un format pe care Gemini îl acceptă sigur. 1 minut ≈ 2 MB.
//  - speak(): citește cu voce tare un răspuns (sinteza vocală a browserului, gratuită), în limba lui.
import { ref } from 'vue'

const SAMPLE_RATE = 16000
export const MAX_SECONDS = 60

/** Limba ultimului mesaj vocal (ex. "ro-RO"), ca răspunsul să fie citit în aceeași limbă. */
export const lastVoiceLang = ref('')
/** Ce mesaj se citește acum (id-ul lui), ca butonul să arate „Stop”. */
export const speakingId = ref(null)

export const canRecord = () =>
  typeof window !== 'undefined' && !!navigator.mediaDevices?.getUserMedia && typeof window.MediaRecorder !== 'undefined'

export const canSpeak = () => typeof window !== 'undefined' && 'speechSynthesis' in window

/**
 * Pornește înregistrarea. Întoarce { stop(), cancel() }:
 *  stop()   → Promise<{ data, mimeType, seconds }> (data = WAV în base64)
 *  cancel() → oprește fără rezultat
 * onTick(secunde) e chemat în fiecare secundă; la MAX_SECONDS se oprește singură (onLimit).
 */
export async function record({ onTick, onLimit } = {}) {
  const stream = await navigator.mediaDevices.getUserMedia({ audio: { channelCount: 1, echoCancellation: true, noiseSuppression: true } })
  const recorder = new MediaRecorder(stream)
  const chunks = []
  recorder.ondataavailable = (e) => e.data.size && chunks.push(e.data)
  const started = Date.now()
  recorder.start()

  let seconds = 0
  const timer = setInterval(() => {
    seconds = Math.floor((Date.now() - started) / 1000)
    onTick?.(seconds)
    if (seconds >= MAX_SECONDS) onLimit?.()
  }, 250)

  const finish = () =>
    new Promise((resolve) => {
      clearInterval(timer)
      recorder.onstop = () => {
        stream.getTracks().forEach((t) => t.stop())
        resolve(new Blob(chunks, { type: recorder.mimeType || 'audio/webm' }))
      }
      if (recorder.state !== 'inactive') recorder.stop()
      else recorder.onstop()
    })

  return {
    async stop() {
      const blob = await finish()
      const data = await toWavBase64(blob)
      return { data, mimeType: 'audio/wav', seconds: Math.round((Date.now() - started) / 1000) }
    },
    async cancel() {
      await finish()
    }
  }
}

/** Orice înregistrare → WAV mono 16 kHz, 16 biți, în base64. */
async function toWavBase64(blob) {
  const Ctx = window.AudioContext || window.webkitAudioContext
  const ctx = new Ctx()
  const audio = await ctx.decodeAudioData(await blob.arrayBuffer())
  ctx.close?.()

  const length = Math.ceil(audio.duration * SAMPLE_RATE)
  const offline = new OfflineAudioContext(1, Math.max(1, length), SAMPLE_RATE)
  const src = offline.createBufferSource()
  src.buffer = audio
  src.connect(offline.destination)
  src.start()
  const samples = (await offline.startRendering()).getChannelData(0)

  const buffer = new ArrayBuffer(44 + samples.length * 2)
  const view = new DataView(buffer)
  const text = (offset, s) => [...s].forEach((c, i) => view.setUint8(offset + i, c.charCodeAt(0)))
  text(0, 'RIFF')
  view.setUint32(4, 36 + samples.length * 2, true)
  text(8, 'WAVE')
  text(12, 'fmt ')
  view.setUint32(16, 16, true) // dimensiunea blocului fmt
  view.setUint16(20, 1, true) // PCM
  view.setUint16(22, 1, true) // mono
  view.setUint32(24, SAMPLE_RATE, true)
  view.setUint32(28, SAMPLE_RATE * 2, true) // bytes pe secundă
  view.setUint16(32, 2, true)
  view.setUint16(34, 16, true) // biți pe eșantion
  text(36, 'data')
  view.setUint32(40, samples.length * 2, true)
  for (let i = 0; i < samples.length; i++) {
    const v = Math.max(-1, Math.min(1, samples[i]))
    view.setInt16(44 + i * 2, v < 0 ? v * 0x8000 : v * 0x7fff, true)
  }

  // base64 pe bucăți (un string mare dintr-o dată poate depăși limita browserului)
  const bytes = new Uint8Array(buffer)
  let binary = ''
  for (let i = 0; i < bytes.length; i += 0x8000) binary += String.fromCharCode(...bytes.subarray(i, i + 0x8000))
  return btoa(binary)
}

/** Limba unui text: diacriticele românești → ro-RO; altfel limba ultimului mesaj vocal sau a browserului. */
function guessLang(text) {
  if (/[ăâîșşțţ]/i.test(text)) return 'ro-RO'
  return lastVoiceLang.value || navigator.language || 'en-US'
}

/** Textul fără Markdown (titluri, steluțe, liste), ca să sune natural când e citit. */
function plain(markdown) {
  return markdown
    .replace(/```[\s\S]*?```/g, ' ')
    .replace(/!\[[^\]]*]\([^)]*\)/g, ' ')
    .replace(/\[([^\]]+)]\([^)]*\)/g, '$1')
    .replace(/[#*_>`~|]/g, ' ')
    .replace(/^\s*[-•]\s+/gm, '')
    .replace(/\s+/g, ' ')
    .trim()
}

/** Citește textul cu voce tare; dacă același mesaj se citește deja, îl oprește. */
export function speak(id, markdown) {
  if (!canSpeak()) return
  const synth = window.speechSynthesis
  if (speakingId.value === id) {
    synth.cancel()
    speakingId.value = null
    return
  }
  synth.cancel()
  const utter = new SpeechSynthesisUtterance(plain(markdown))
  const lang = guessLang(markdown)
  utter.lang = lang
  const voice = synth.getVoices().find((v) => v.lang?.toLowerCase().startsWith(lang.slice(0, 2).toLowerCase()))
  if (voice) utter.voice = voice
  utter.onend = utter.onerror = () => {
    if (speakingId.value === id) speakingId.value = null
  }
  speakingId.value = id
  synth.speak(utter)
}

export function stopSpeaking() {
  if (canSpeak()) window.speechSynthesis.cancel()
  speakingId.value = null
}
