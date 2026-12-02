<script setup>
// Sign in: email + parolă → POST /api/auth/login, sau Google. Token-ul se salvează în localStorage.
import { ref } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import AuthShell from '@/components/app/AuthShell.vue'
import AuthField from '@/components/app/AuthField.vue'
import GoogleButton from '@/components/app/GoogleButton.vue'
import '@/components/app/auth.css'
import { login } from '@/stores/auth'

const route = useRoute()
const router = useRouter()
const email = ref('')
const password = ref('')
const busy = ref(false)
const error = ref('')

const goOn = () => router.replace(typeof route.query.redirect === 'string' ? route.query.redirect : '/')

async function submit() {
  error.value = ''
  if (!email.value.trim() || !password.value) {
    error.value = 'Enter your email and password.'
    return
  }
  busy.value = true
  try {
    await login(email.value.trim(), password.value)
    goOn()
  } catch (err) {
    error.value = err.message || 'Sign in failed.'
  } finally {
    busy.value = false
  }
}
</script>

<template>
  <AuthShell
    eyebrow="WELCOME BACK"
    title="Sign in."
    subtitle="Your wardrobe, outfit journal and personal stylist are waiting."
  >
    <form class="stack" style="gap: 20px" @submit.prevent="submit">
      <p v-if="route.query.expired" class="auth-note">Your session expired. Please sign in again.</p>
      <p v-if="error" class="auth-error">{{ error }}</p>
      <AuthField v-model="email" label="EMAIL" type="email" placeholder="you@example.com" autocomplete="email" />
      <AuthField v-model="password" label="PASSWORD" type="password" placeholder="Your password" autocomplete="current-password" />
      <RouterLink to="/forgot-password" class="forgot-link">Forgot password?</RouterLink>
      <button class="auth-btn" type="submit" :disabled="busy">
        <span v-if="busy" class="spinner small light"></span>
        <span v-else>Sign in</span>
      </button>
    </form>
    <GoogleButton @success="goOn" @error="(m) => (error = m)" />

    <template #footer>
      <p class="auth-switch">New here? <RouterLink to="/register">Create an account</RouterLink></p>
      <p class="auth-switch"><RouterLink to="/privacy">Privacy</RouterLink></p>
    </template>
  </AuthShell>
</template>
