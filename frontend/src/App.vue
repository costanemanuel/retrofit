<script setup>
// Site-ul are două interfețe și o alege pe cea potrivită ecranului:
//  - PC  → DesktopShell: interfața clasică RetroFit (paginile editoriale, garderoba cu formularul mare)
//  - telefon → MobileShell: exact interfața aplicației mobile (bara verde jos, aceleași ecrane)
// Datele, contul și backend-ul sunt aceleași; se schimbă doar felul în care sunt afișate.
import { watchEffect } from 'vue'
import AppDialog from '@/components/app/AppDialog.vue'
import CameraSheet from '@/components/app/CameraSheet.vue'
import PhotoSheet from '@/components/app/PhotoSheet.vue'
import DesktopShell from '@/components/shell/DesktopShell.vue'
import MobileShell from '@/components/shell/MobileShell.vue'
import { isDesktop } from '@/lib/viewport'

// Clasa de pe <html> spune CSS-ului global ce interfață e activă (fundal, scroll)
watchEffect(() => {
  document.documentElement.classList.toggle('desktop-ui', isDesktop.value)
  document.documentElement.classList.toggle('mobile-ui', !isDesktop.value)
})
</script>

<template>
  <DesktopShell v-if="isDesktop" />
  <MobileShell v-else />
  <!-- Ferestrele comune (alegerea pozei pe telefon/tabletă, camera web pe PC, confirmări) -->
  <div class="m-app">
    <PhotoSheet />
    <CameraSheet />
    <AppDialog />
  </div>
</template>
