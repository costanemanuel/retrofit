<script setup>
import { ref, computed } from 'vue'
import { useRoute, useRouter, RouterLink } from 'vue-router'
import AuthShell from '@/components/auth/AuthShell.vue'
import GoogleSignInButton from '@/components/auth/GoogleSignInButton.vue'
import { register } from '@/stores/auth'

const route = useRoute()
const router = useRouter()

const username = ref('')
const email = ref('')
const password = ref('')
const confirm = ref('')
const error = ref('')
const loading = ref(false)

const redirectTarget = computed(() => {
  const r = route.query.redirect
  return typeof r === 'string' && r.startsWith('/') && !r.startsWith('//') ? r : '/wardrobe'
})

const validate = () => {
  if (username.value.trim().length < 2) return 'Choose a display name (at least 2 characters).'
  if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email.value.trim())) return 'Enter a valid email address.'
  if (password.value.length < 8) return 'The password must have at least 8 characters.'
  if (password.value !== confirm.value) return 'The two passwords do not match.'
  return ''
}

const submit = async () => {
  if (loading.value) return
  error.value = validate()
  if (error.value) return
  loading.value = true
  try {
    await register(username.value.trim(), email.value.trim(), password.value)
    router.replace(redirectTarget.value)
  } catch (err) {
    error.value = err.message
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <AuthShell eyebrow="JOIN RETROFIT" title="Build your archive." subtitle="Log the pieces you own, track what you wear and get outfit advice built from your own wardrobe.">
    <form class="rf-form" novalidate @submit.prevent="submit">
      <p v-if="error" class="rf-error" role="alert">{{ error }}</p>

      <label class="rf-field">
        <span class="rf-label">Display name</span>
        <input v-model="username" class="rf-input" type="text" autocomplete="nickname" maxlength="40" required />
      </label>

      <label class="rf-field">
        <span class="rf-label">Email</span>
        <input v-model="email" class="rf-input" type="email" autocomplete="email" inputmode="email" required />
      </label>

      <label class="rf-field">
        <span class="rf-label">Password</span>
        <input v-model="password" class="rf-input" type="password" autocomplete="new-password" minlength="8" required />
        <span class="rf-hint">At least 8 characters.</span>
      </label>

      <label class="rf-field">
        <span class="rf-label">Confirm password</span>
        <input v-model="confirm" class="rf-input" type="password" autocomplete="new-password" required />
      </label>

      <button class="rf-btn rf-btn-primary" type="submit" :disabled="loading">
        {{ loading ? 'Creating account…' : 'Create account' }}
      </button>

      <GoogleSignInButton text="signup_with" @success="router.replace(redirectTarget)" @error="error = $event" />

      <p class="rf-hint">
        Already have an account?
        <RouterLink class="rf-link" :to="{ name: 'login', query: route.query.redirect ? { redirect: route.query.redirect } : {} }">
          Sign in
        </RouterLink>
        · <RouterLink class="rf-link" to="/privacy">Privacy</RouterLink>
      </p>
    </form>
  </AuthShell>
</template>
