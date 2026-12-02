<script setup>
// Câmp subliniat cu etichetă cu majuscule — stilul formularelor de login din aplicație.
defineOptions({ inheritAttrs: false })
defineProps({ label: { type: String, required: true } })
const model = defineModel({ type: String, default: '' })
</script>

<template>
  <label class="auth-field">
    <span class="label">{{ label }}</span>
    <input v-model="model" v-bind="$attrs" class="input" />
  </label>
</template>

<style scoped>
.auth-field { display: flex; flex-direction: column; gap: 4px; }
.label { font-weight: 500; font-size: 11px; letter-spacing: 2.2px; color: var(--muted); transition: color 0.15s; }
.auth-field:focus-within .label { color: var(--ink); }
.input {
  border: 0;
  border-bottom: 1px solid rgba(27, 45, 30, 0.22);
  background: transparent;
  outline: 0;
  padding: 10px 0;
  font-family: var(--sans);
  font-size: 16px;
  color: var(--ink);
  transition: border-color 0.15s;
}
.input:focus { border-bottom: 1.5px solid var(--ink); }
.input::placeholder { color: rgba(74, 64, 51, 0.35); }
</style>
