<script setup>
// „Listen”: citește cu voce tare un răspuns al stilistului, în limba lui (sinteza vocală a browserului).
import AppIcon from './AppIcon.vue'
import { canSpeak, speak, speakingId } from '@/lib/voice'

defineProps({ id: { type: [String, Number], required: true }, text: { type: String, required: true } })
const supported = canSpeak()
</script>

<template>
  <button v-if="supported" type="button" class="speak" @click="speak(id, text)">
    <AppIcon name="speaker" :size="14" />{{ speakingId === id ? 'Stop' : 'Listen' }}
  </button>
</template>

<style scoped>
.speak {
  margin-top: 6px;
  padding: 3px 9px 3px 7px;
  border: 1px solid rgba(69, 58, 38, 0.2);
  border-radius: 999px;
  background: transparent;
  display: inline-flex;
  align-items: center;
  gap: 5px;
  font: inherit;
  font-size: 11px;
  letter-spacing: 0.5px;
  color: inherit;
  opacity: 0.75;
  cursor: pointer;
}
.speak:hover { opacity: 1; }
</style>
