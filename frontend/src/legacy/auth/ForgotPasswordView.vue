<script setup>
// Forgot password (PC), pasul 1: emailul → POST /api/auth/forgot-password → link pe email.
// Mesajul de după trimitere e același, existe sau nu contul (ca să nu se poată afla ce emailuri au cont).
import { ref } from 'vue'
import { RouterLink } from 'vue-router'
import AuthShell from '@/components/auth/AuthShell.vue'
import { authApi } from '@/api'

const email = ref('')
const error = ref('')
const sent = ref(false)
const loading = ref(false)

const submit = async () => {
  if (loading.value) return
  error.value = ''
  if (!email.value.trim()) {
    error.value = 'Enter the email of your account.'
    return
  }
  loading.value = true
  try {
    await authApi.forgotPassword(email.value.trim())
    sent.value = true
  } catch (err) {
    error.value = err.message
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <AuthShell eyebrow="FORGOT PASSWORD" title="Reset it." subtitle="Enter your email and we'll send you a link to choose a new password.">
    <div v-if="sent" class="rf-form">
      <p class="rf-success" role="status">
        If an account exists for <strong>{{ email }}</strong>, the link is on its way. It is valid for 30 minutes —
        check your spam folder too.
      </p>
      <RouterLink class="rf-btn rf-btn-primary" to="/login">Back to sign in</RouterLink>
    </div>

    <form v-else class="rf-form" novalidate @submit.prevent="submit">
      <p v-if="error" class="rf-error" role="alert">{{ error }}</p>
      <label class="rf-field">
        <span class="rf-label">Email</span>
        <input v-model="email" class="rf-input" type="email" autocomplete="email" inputmode="email" required />
      </label>
      <button class="rf-btn rf-btn-primary" type="submit" :disabled="loading">
        {{ loading ? 'Sending…' : 'Send reset link' }}
      </button>
      <p class="rf-hint">Remembered it? <RouterLink class="rf-link" to="/login">Sign in</RouterLink></p>
    </form>
  </AuthShell>
</template>

<style scoped>
/* butonul-link arată ca butoanele din formular */
a.rf-btn { display: block; text-align: center; text-decoration: none; }
</style>
