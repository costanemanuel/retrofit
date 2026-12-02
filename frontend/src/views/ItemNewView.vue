<script setup>
// Piesă nouă → POST /api/wardrobe, apoi înapoi la garderobă.
//
// "Scan with AI": alegi o poză (pe PC din fișiere, pe telefon cameră sau galerie), iar POST /api/wardrobe/scan
// o trimite la Gemini, care recunoaște piesa: nume, categorie, culori, material, model, croială, anotimpuri.
// Le punem în formular și păstrăm poza atașată, deci doar verifici și apeși Save.
// Cu ?scan=1 (butonul din garderobă) alegerea pozei pornește imediat.
// Poza rămâne în browser până există piesa (avem nevoie de id), apoi PUT /api/wardrobe/{id}/photo.
import { onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import AppIcon from '@/components/app/AppIcon.vue'
import ItemForm from '@/components/app/ItemForm.vue'
import { wardrobeApi } from '@/api'
import { alertDialog } from '@/lib/dialog'
import { choosePhoto, isTouchDevice } from '@/lib/photo'
import { DEFAULT_FORM, scanToForm } from '@/lib/wardrobe'

const route = useRoute()
const router = useRouter()
const photo = ref(null) // { uri, mimeType, data }
const form = ref({ ...DEFAULT_FORM })
const formKey = ref(0) // se schimbă → formularul se reconstruiește cu valorile AI-ului
const scanning = ref(false)
const scanned = ref(false)
const touch = isTouchDevice()

async function startScan() {
  const picked = await choosePhoto()
  if (!picked) return
  photo.value = picked
  scanning.value = true
  try {
    const result = await wardrobeApi.scan({ mimeType: picked.mimeType, data: picked.data })
    form.value = scanToForm(result)
    formKey.value++
    scanned.value = true
  } catch (e) {
    alertDialog({
      title: 'Could not recognise the piece',
      message: `${e.message || 'Try again.'} You can still fill it in by hand — the photo stays attached.`
    })
  } finally {
    scanning.value = false
  }
}

async function pickPhoto() {
  const picked = await choosePhoto()
  if (picked) photo.value = picked
}

async function save(payload) {
  const created = await wardrobeApi.create(payload)
  if (photo.value) {
    try {
      await wardrobeApi.setPhoto(created.id, { mimeType: photo.value.mimeType, data: photo.value.data })
    } catch (e) {
      await alertDialog({ title: 'Piece saved, photo not uploaded', message: `${e.message || ''} Open the piece to try again.` })
    }
  }
  router.push('/wardrobe')
}

// Pe PC browserul nu lasă să deschidem fereastra de fișiere fără un click, deci acolo arătăm doar butonul.
onMounted(() => {
  if (route.query.scan && touch) startScan()
})
</script>

<template>
  <div class="screen">
    <div v-if="scanning" class="scanning">
      <img v-if="photo" :src="photo.uri" alt="" />
      <div class="scanning-shade">
        <span class="spinner light"></span>
        <h2 class="scanning-title">Identifying the piece…</h2>
        <p class="scanning-text">The AI is reading the color, fabric, pattern and fit.</p>
      </div>
    </div>

    <div v-else-if="scanned" class="done">
      <AppIcon name="sparkle" :size="18" color="var(--gold-deep)" />
      <span class="done-text">Filled in by AI — check the details, then save.</span>
      <button class="again" type="button" @click="startScan">Scan again</button>
    </div>

    <section v-else :class="['green-card', 'scan-card', { pulse: route.query.scan && !touch }]">
      <div>
        <p class="kicker light">AI scan</p>
        <h2 class="scan-title">Photograph it.<br />We fill in the rest.</h2>
        <p class="scan-text">
          Name, category, colors, fabric and fit, recognised from one photo.
          <template v-if="!touch">Choose a photo from your computer.</template>
        </p>
      </div>
      <button class="gold-btn" type="button" @click="startScan">
        <AppIcon :name="touch ? 'camera' : 'image'" :size="17" />{{ touch ? 'Scan with AI' : 'Choose a photo' }}
      </button>
    </section>

    <ItemForm
      :key="formKey"
      :initial="form"
      submit-label="Save piece"
      :on-submit="save"
      :photo="photo?.uri || null"
      can-photo
      @choose-photo="pickPhoto"
      @remove-photo="photo = null"
    />
  </div>
</template>

<style scoped>
.scan-title { margin: 6px 0 0; font-family: var(--serif); font-style: italic; font-weight: 600; font-size: 27px; line-height: 1.25; color: #fff8ec; }
.scan-text { margin: 8px 0 0; font-size: 13.5px; line-height: 1.5; color: rgba(244, 238, 228, 0.75); }
.scan-card .gold-btn { margin-top: 16px; width: 100%; }
.pulse .gold-btn { animation: pulse 1.6s ease-in-out 2; }
@keyframes pulse { 50% { box-shadow: 0 0 0 8px rgba(229, 201, 155, 0.25); } }

.scanning { position: relative; aspect-ratio: 1; max-height: 460px; border-radius: 22px; overflow: hidden; background: var(--ink); }
.scanning img { position: absolute; inset: 0; width: 100%; height: 100%; object-fit: cover; }
.scanning-shade {
  position: absolute;
  inset: 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 10px;
  padding: 24px;
  background: rgba(27, 45, 30, 0.62);
  text-align: center;
}
.scanning-shade .spinner { margin: 0; width: 34px; height: 34px; }
.scanning-title { margin: 0; font-family: var(--serif); font-style: italic; font-weight: 600; font-size: 24px; color: #fff8ec; }
.scanning-text { margin: 0; font-size: 13.5px; color: rgba(244, 238, 228, 0.8); }

.done {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 14px;
  border-radius: 16px;
  background: rgba(229, 201, 155, 0.22);
  border: 1px solid rgba(169, 130, 63, 0.35);
}
.done-text { flex: 1; font-weight: 500; font-size: 13.5px; line-height: 1.4; color: var(--ink); }
.again { border: 0; background: none; font-weight: 600; font-size: 13.5px; color: var(--gold-deep); cursor: pointer; }

@media (min-width: 821px) {
  .scan-card { display: flex; align-items: center; justify-content: space-between; gap: 30px; }
  .scan-card .gold-btn { margin-top: 0; width: auto; flex-shrink: 0; }
  .scan-title br { display: none; }
  .scanning { max-width: 460px; }
}
</style>
