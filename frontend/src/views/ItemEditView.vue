<script setup>
// O piesă: id-ul vine din adresă (/item/42).
// Save → PUT /api/wardrobe/{id}; Delete → DELETE /api/wardrobe/{id};
// Poza → PUT /api/wardrobe/{id}/photo imediat (serverul o micșorează și o salvează).
// "Ask the stylist" deschide chatul AI cu o întrebare despre piesa asta deja scrisă.
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import AppIcon from '@/components/app/AppIcon.vue'
import ItemForm from '@/components/app/ItemForm.vue'
import { cachedWardrobe, wardrobeApi } from '@/api'
import { alertDialog, confirmDialog } from '@/lib/dialog'
import { dynamicTitle } from '@/lib/pageTitle'
import { choosePhoto, photoUrl } from '@/lib/photo'
import { itemName, itemToForm } from '@/lib/wardrobe'

const route = useRoute()
const router = useRouter()
const id = String(route.params.id)
const item = ref(cachedWardrobe()?.find((i) => String(i.id) === id) ?? null)
const error = ref('')
const photoBusy = ref(false)

watch(item, (i) => { if (i) dynamicTitle.value = itemName(i) }, { immediate: true })

onMounted(() => {
  wardrobeApi
    .list()
    .then((list) => {
      const found = list.find((i) => String(i.id) === id)
      if (found) item.value = item.value ?? found
      else error.value = 'This piece no longer exists.'
    })
    .catch((e) => (error.value = e.message || 'Could not load the piece.'))
})

const since = computed(() => (item.value?.addedAt ? new Date(item.value.addedAt).toLocaleDateString() : ''))

async function changePhoto() {
  const picked = await choosePhoto()
  if (!picked) return
  photoBusy.value = true
  try {
    item.value = await wardrobeApi.setPhoto(item.value.id, { mimeType: picked.mimeType, data: picked.data })
  } catch (e) {
    alertDialog({ title: 'Could not upload the photo', message: e.message || 'Try again.' })
  } finally {
    photoBusy.value = false
  }
}

async function removePhoto() {
  if (!(await confirmDialog({ title: 'Remove photo?', message: 'The piece will show its drawing again.', confirmLabel: 'Remove', danger: true }))) return
  photoBusy.value = true
  try {
    item.value = await wardrobeApi.removePhoto(item.value.id)
  } catch (e) {
    alertDialog({ title: 'Could not remove the photo', message: e.message || 'Try again.' })
  } finally {
    photoBusy.value = false
  }
}

// „In the laundry”: Today nu propune piesa până o marchezi curată
async function toggleLaundry() {
  try {
    item.value = await wardrobeApi.setLaundry(item.value.id, !item.value.inLaundry)
  } catch (e) {
    error.value = e.message || 'Could not update the piece.'
  }
}

async function save(payload) {
  await wardrobeApi.update(item.value.id, payload)
  router.push('/wardrobe')
}

async function remove() {
  const ok = await confirmDialog({
    title: 'Delete piece?',
    message: `“${itemName(item.value)}” will be removed from your wardrobe.`,
    confirmLabel: 'Delete',
    danger: true
  })
  if (!ok) return
  try {
    await wardrobeApi.remove(item.value.id)
    router.push('/wardrobe')
  } catch (e) {
    alertDialog({ title: 'Could not delete', message: e.message || 'Try again.' })
  }
}

function askStylist() {
  router.push({ path: '/stylist', query: { ask: `What should I wear with my ${itemName(item.value)}?` } })
}
</script>

<template>
  <div class="screen">
    <div v-if="!item" class="center">
      <p v-if="error" class="error-text">{{ error }}</p>
      <div v-else class="spinner"></div>
    </div>

    <template v-else>
      <ItemForm
        :initial="itemToForm(item)"
        submit-label="Save changes"
        :on-submit="save"
        :photo="photoUrl(item)"
        :photo-busy="photoBusy"
        can-photo
        @choose-photo="changePhoto"
        @remove-photo="removePhoto"
      >
        <template #preview-extra>
          <button class="link-row" type="button" @click="askStylist">
            <AppIcon name="sparkle" :size="20" /><span class="label">Ask the stylist what to wear with it</span>
            <AppIcon name="chevron-right" :size="18" color="var(--muted)" />
          </button>
          <button class="link-row" type="button" @click="toggleLaundry">
            <AppIcon :name="item.inLaundry ? 'check' : 'history'" :size="20" />
            <span class="label">{{ item.inLaundry ? 'In the laundry — tap when it’s clean' : 'Put it in the laundry' }}</span>
          </button>
          <p v-if="since" class="hint since">In your wardrobe since {{ since }}</p>
        </template>
        <template #footer>
          <button class="btn btn-danger block" type="button" @click="remove"><AppIcon name="trash" :size="18" />Delete piece</button>
        </template>
      </ItemForm>
    </template>
  </div>
</template>

<style scoped>
.center { padding: 40px 0; text-align: center; }
.since { text-align: center; font-size: 12.5px; }
</style>
