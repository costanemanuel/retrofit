// Real photos of wardrobe pieces — the website version of mobile/src/lib/photo.ts.
//  - photoUrl(item): where the photo lives on the backend (null = no photo, show the drawing)
//  - choosePhoto(): asks for a photo. On a phone: "Take a photo" or "Choose from gallery" (like the app).
//    On a PC (no camera): opens the file picker straight away.
//  - The picked image is shrunk in the browser (canvas, max 1600px, JPEG) before upload,
//    so even a 12 MB phone photo uploads in a second. The server shrinks it again to 1000px.
import { reactive } from 'vue'
import { API_BASE } from '@/api/http'

export function photoUrl(item) {
  return item?.photoVersion ? `${API_BASE}/api/wardrobe/${item.id}/photo?v=${item.photoVersion}` : null
}

/** Phones and tablets (touch screen, no mouse) get the camera option. */
export const isTouchDevice = () =>
  typeof window !== 'undefined' && window.matchMedia('(hover: none) and (pointer: coarse)').matches

/** State of the "camera or gallery?" sheet (shown by <PhotoSheet /> in App.vue). multiple = gallery lets you pick several. */
export const photoSheet = reactive({ open: false, resolve: null, multiple: false })

const MAX_SIDE = 1600
/** Câte poze se pot alege deodată (fiecare scanare AI consumă din limita zilnică). */
export const MAX_AT_ONCE = 10

function shrink(file) {
  return new Promise((resolve, reject) => {
    const url = URL.createObjectURL(file)
    const img = new Image()
    img.onload = () => {
      const scale = Math.min(1, MAX_SIDE / Math.max(img.naturalWidth, img.naturalHeight))
      const w = Math.round(img.naturalWidth * scale)
      const h = Math.round(img.naturalHeight * scale)
      const canvas = document.createElement('canvas')
      canvas.width = w
      canvas.height = h
      const ctx = canvas.getContext('2d')
      ctx.fillStyle = '#fff'
      ctx.fillRect(0, 0, w, h)
      ctx.drawImage(img, 0, 0, w, h)
      URL.revokeObjectURL(url)
      const dataUrl = canvas.toDataURL('image/jpeg', 0.85)
      canvas.toBlob(
        (blob) => resolve({ uri: URL.createObjectURL(blob), mimeType: 'image/jpeg', data: dataUrl.split(',')[1] }),
        'image/jpeg',
        0.85
      )
    }
    img.onerror = () => {
      URL.revokeObjectURL(url)
      reject(new Error('This file is not an image the browser can open. Use a JPG or PNG.'))
    }
    img.src = url
  })
}

/**
 * Opens the system picker. capture = true asks the phone for the camera directly.
 * multiple = true lets the user select several photos and resolves with an ARRAY (empty if cancelled).
 */
export function openFilePicker({ capture = false, multiple = false } = {}) {
  return new Promise((resolve) => {
    const input = document.createElement('input')
    input.type = 'file'
    input.accept = 'image/*'
    if (capture) input.setAttribute('capture', 'environment')
    if (multiple) input.multiple = true
    input.style.display = 'none'
    let done = false
    const finish = (value) => {
      if (done) return
      done = true
      input.remove()
      resolve(value)
    }
    input.addEventListener('change', async () => {
      const files = [...(input.files || [])]
      if (multiple) {
        // fiecare poză se micșorează; cele care nu sunt imagini valide sunt sărite
        const shrunk = await Promise.all(files.slice(0, MAX_AT_ONCE).map((f) => shrink(f).catch(() => null)))
        return finish(shrunk.filter(Boolean))
      }
      if (!files[0]) return finish(null)
      try {
        finish(await shrink(files[0]))
      } catch (err) {
        window.alert(err.message)
        finish(null)
      }
    })
    input.addEventListener('cancel', () => finish(multiple ? [] : null))
    document.body.appendChild(input)
    input.click()
  })
}

/** Returns the chosen photo ({ uri, mimeType, data }) or null if cancelled. */
export function choosePhoto() {
  if (!isTouchDevice()) return openFilePicker()
  return new Promise((resolve) => {
    photoSheet.multiple = false
    photoSheet.resolve = resolve
    photoSheet.open = true
  })
}

/**
 * Several photos at once (e.g. scanning your first pieces). Returns an array (empty if cancelled).
 * On a PC: the file picker with multi-select (Ctrl / Shift + click).
 * On a phone: "Take a photo" (one) or "Choose from gallery" (several).
 */
export function choosePhotos() {
  if (!isTouchDevice()) return openFilePicker({ multiple: true })
  return new Promise((resolve) => {
    photoSheet.multiple = true
    photoSheet.resolve = (value) => resolve(Array.isArray(value) ? value : value ? [value] : [])
    photoSheet.open = true
  })
}

/** State of the webcam window on a PC (shown by <CameraSheet /> in App.vue). */
export const cameraSheet = reactive({ open: false, resolve: null })

/**
 * "Take a photo" straight away.
 * On a phone: opens the camera app directly (capture). On a PC: opens the webcam window.
 * Returns the photo ({ uri, mimeType, data }) or null if cancelled.
 */
export function takePhoto() {
  if (isTouchDevice()) return openFilePicker({ capture: true })
  return new Promise((resolve) => {
    cameraSheet.resolve = resolve
    cameraSheet.open = true
  })
}

/** Turns a frame of the webcam (<video>) into the same { uri, mimeType, data } as a chosen file. */
export function captureFrame(video) {
  return new Promise((resolve) => {
    const scale = Math.min(1, MAX_SIDE / Math.max(video.videoWidth, video.videoHeight))
    const w = Math.round(video.videoWidth * scale)
    const h = Math.round(video.videoHeight * scale)
    const canvas = document.createElement('canvas')
    canvas.width = w
    canvas.height = h
    canvas.getContext('2d').drawImage(video, 0, 0, w, h)
    const dataUrl = canvas.toDataURL('image/jpeg', 0.85)
    canvas.toBlob((blob) => resolve({ uri: URL.createObjectURL(blob), mimeType: 'image/jpeg', data: dataUrl.split(',')[1] }), 'image/jpeg', 0.85)
  })
}

/**
 * Decupează o piesă dintr-o poză cu mai multe haine („Add several at once”).
 * box = [sus, stânga, jos, dreapta] de la 0 la 1000, cum îl dă AI-ul. Lasă puțin spațiu în jur
 * și pune piesa pe un pătrat alb, ca în garderobă. Întoarce { uri, mimeType, data } ca o poză aleasă.
 */
export function cropPhoto(photo, box) {
  return new Promise((resolve, reject) => {
    const img = new Image()
    img.onload = () => {
      const W = img.naturalWidth
      const H = img.naturalHeight
      let [top, left, bottom, right] = box.map((v) => v / 1000)
      const padX = (right - left) * 0.08
      const padY = (bottom - top) * 0.08
      left = Math.max(0, left - padX)
      right = Math.min(1, right + padX)
      top = Math.max(0, top - padY)
      bottom = Math.min(1, bottom + padY)
      const sx = left * W
      const sy = top * H
      const sw = Math.max(1, (right - left) * W)
      const sh = Math.max(1, (bottom - top) * H)
      const side = Math.min(1000, Math.round(Math.max(sw, sh)))
      const scale = side / Math.max(sw, sh)
      const canvas = document.createElement('canvas')
      canvas.width = side
      canvas.height = side
      const ctx = canvas.getContext('2d')
      ctx.fillStyle = '#fff'
      ctx.fillRect(0, 0, side, side)
      const dw = sw * scale
      const dh = sh * scale
      ctx.drawImage(img, sx, sy, sw, sh, (side - dw) / 2, (side - dh) / 2, dw, dh)
      const dataUrl = canvas.toDataURL('image/jpeg', 0.88)
      canvas.toBlob((blob) => resolve({ uri: URL.createObjectURL(blob), mimeType: 'image/jpeg', data: dataUrl.split(',')[1] }), 'image/jpeg', 0.88)
    }
    img.onerror = () => reject(new Error('Could not cut out this piece.'))
    img.src = photo.uri
  })
}
