<script setup>
// Fereastra de confirmare / mesaj, în stilul aplicației (vezi lib/dialog.js).
import { closeDialog, dialog } from '@/lib/dialog'
</script>

<template>
  <Transition name="dlg">
    <div v-if="dialog.open" class="overlay" @click.self="closeDialog(false)">
      <div class="box glass-card" role="dialog" aria-modal="true">
        <h3 class="title-md">{{ dialog.title }}</h3>
        <p v-if="dialog.message" class="lead">{{ dialog.message }}</p>
        <div class="actions">
          <button v-if="dialog.cancelLabel" class="btn btn-secondary" type="button" @click="closeDialog(false)">
            {{ dialog.cancelLabel }}
          </button>
          <button :class="['btn', dialog.danger ? 'btn-danger' : 'btn-primary']" type="button" @click="closeDialog(true)">
            {{ dialog.confirmLabel }}
          </button>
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
  background: rgba(19, 33, 24, 0.35);
}
.box { width: 100%; max-width: 420px; display: flex; flex-direction: column; gap: 12px; }
.actions { display: flex; gap: 10px; justify-content: flex-end; margin-top: 6px; flex-wrap: wrap; }
.actions .btn { min-height: 46px; flex: 1; }
.dlg-enter-active, .dlg-leave-active { transition: opacity 0.18s; }
.dlg-enter-from, .dlg-leave-to { opacity: 0; }
</style>
