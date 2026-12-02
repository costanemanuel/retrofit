<script setup>
import { ref, computed } from 'vue'
import { useRoute, useRouter, RouterLink } from 'vue-router'
import AuthShell from '@/components/auth/AuthShell.vue'
import GoogleSignInButton from '@/components/auth/GoogleSignInButton.vue'
import { login } from '@/stores/auth'

const route = useRoute()
const router = useRouter()

const email = ref('')
const password = ref('')
const error = ref('')
const loading = ref(false)

const expired = computed(() => route.query.expired === '1')

// Acceptăm doar redirect-uri interne (care încep cu "/"), ca să nu poată fi trimis userul pe alt site
const redirectTarget = computed(() => {
  const r = route.query.redirect
  return typeof r === 'string' && r.startsWith('/') && !r.startsWith('//') ? r : '/wardrobe'
})

const submit = async () => {
  if (loading.value) return
  error.value = ''
  if (!email.value.trim() || !password.value) {
    error.value = 'Enter your email and password.'
    return
  }
  loading.value = true
  try {
    await login(email.value.trim(), password.value)
    router.replace(redirectTarget.value)
  } catch (err) {
    error.value = err.message
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <AuthShell eyebrow="WELCOME BACK" title="Sign in." subtitle="Your wardrobe, outfit journal and personal stylist are waiting.">
    <form class="rf-form" novalidate @submit.prevent="submit">
      <p v-if="expired && !error" class="rf-error">Your session has expired. Please sign in again.</p>
      <p v-if="error" class="rf-error" role="alert">{{ error }}</p>

      <label class="rf-field">
        <span class="rf-label">Email</span>
        <input v-model="email" class="rf-input" type="email" autocomplete="email" inputmode="email" required />
      </label>

      <label class="rf-field">
        <span class="rf-label">Password</span>
        <input v-model="password" class="rf-input" type="password" autocomplete="current-password" required />
      </label>
      <RouterLink class="rf-link forgot-link" to="/forgot-password">Forgot password?</RouterLink>

      <button class="rf-btn rf-btn-primary" type="submit" :disabled="loading">
        {{ loading ? 'Signing in…' : 'Sign in' }}
      </button>

      <GoogleSignInButton text="signin_with" @success="router.replace(redirectTarget)" @error="error = $event" />

      <p class="rf-hint">
        New to RetroFit?
        <RouterLink class="rf-link" :to="{ name: 'register', query: route.query.redirect ? { redirect: route.query.redirect } : {} }">
          Create an account
        </RouterLink>
        · <RouterLink class="rf-link" to="/privacy">Privacy</RouterLink>
      </p>
    </form>
  </AuthShell>
</template>

<style scoped>
.forgot-link { align-self: flex-end; margin-top: -0.6rem; font-size: 0.8rem; }
</style>
