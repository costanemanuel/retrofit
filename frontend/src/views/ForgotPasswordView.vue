<script setup>
// Forgot password (telefon), pasul 1: emailul → POST /api/auth/forgot-password → link pe email.
import { ref } from 'vue'
import { RouterLink } from 'vue-router'
import AuthShell from '@/components/app/AuthShell.vue'
import AuthField from '@/components/app/AuthField.vue'
import '@/components/app/auth.css'
import { authApi } from '@/api'

const email = ref('')
const error = ref('')
const sent = ref(false)
const busy = ref(false)

async function submit() {
  error.value = ''
  if (!email.value.trim()) {
    error.value = 'Enter the email of your account.'
    return
  }
  busy.value = true
  try {
    await authApi.forgotPassword(email.value.trim())
    sent.value = true
  } catch (err) {
    error.value = err.message || 'Could not send the link.'
  } finally {
    busy.value = false
  }
}
</script>

<template>
  <AuthShell eyebrow="FORGOT PASSWORD" title="Reset it." subtitle="Enter your email and we'll send you a link to choose a new password.">
    <div v-if="sent" class="stack" style="gap: 20px">
      <p class="auth-note">
        If an account exists for <strong>{{ email }}</strong>, the link is on its way. It is valid for 30 minutes — check your spam folder too.
      </p>
      <RouterLink to="/login" class="auth-btn">Back to sign in</RouterLink>
    </div>

    <form v-else class="stack" style="gap: 20px" @submit.prevent="submit">
      <p v-if="error" class="auth-error">{{ error }}</p>
      <AuthField v-model="email" label="EMAIL" type="email" placeholder="you@example.com" autocomplete="email" />
      <button class="auth-btn" type="submit" :disabled="busy">
        <span v-if="busy" class="spinner small light"></span>
        <span v-else>Send reset link</span>
      </button>
    </form>

    <template #footer>
      <p class="auth-switch">Remembered it? <RouterLink to="/login">Sign in</RouterLink></p>
    </template>
  </AuthShell>
</template>
