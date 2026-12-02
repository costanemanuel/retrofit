<script setup>
// Forgot password (PC), pasul 2: pagina din link-ul primit pe email (/reset-password?token=...).
// Parola nouă → POST /api/auth/reset-password → apoi te poți loga.
import { ref } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import AuthShell from '@/components/auth/AuthShell.vue'
import { authApi } from '@/api'

const route = useRoute()
const token = typeof route.query.token === 'string' ? route.query.token : ''
const password = ref('')
const confirm = ref('')
const error = ref(token ? '' : 'This link is incomplete. Open it again from the email, or ask for a new one.')
const done = ref(false)
const loading = ref(false)

const submit = async () => {
  if (loading.value || !token) return
  error.value = ''
  if (password.value.length < 8) {
    error.value = 'The password must have at least 8 characters.'
    return
  }
  if (password.value !== confirm.value) {
    error.value = 'The two passwords do not match.'
    return
  }
  loading.value = true
  try {
    await authApi.resetPassword(token, password.value)
    done.value = true
  } catch (err) {
    error.value = err.message
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <AuthShell eyebrow="NEW PASSWORD" title="Choose a new one." subtitle="At least 8 characters. You'll use it to sign in from now on.">
    <div v-if="done" class="rf-form">
      <p class="rf-success" role="status">Your password was changed. You can sign in now.</p>
      <RouterLink class="rf-btn rf-btn-primary" to="/login">Sign in</RouterLink>
    </div>

    <form v-else class="rf-form" novalidate @submit.prevent="submit">
      <p v-if="error" class="rf-error" role="alert">{{ error }}</p>
      <label class="rf-field">
        <span class="rf-label">New password</span>
        <input v-model="password" class="rf-input" type="password" autocomplete="new-password" required />
      </label>
      <label class="rf-field">
        <span class="rf-label">Confirm password</span>
        <input v-model="confirm" class="rf-input" type="password" autocomplete="new-password" required />
      </label>
      <button class="rf-btn rf-btn-primary" type="submit" :disabled="loading || !token">
        {{ loading ? 'Saving…' : 'Save new password' }}
      </button>
      <p class="rf-hint">Link expired? <RouterLink class="rf-link" to="/forgot-password">Ask for a new one</RouterLink></p>
    </form>
  </AuthShell>
</template>

<style scoped>
/* butonul-link arată ca butoanele din formular */
a.rf-btn { display: block; text-align: center; text-decoration: none; }
</style>
