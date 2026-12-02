<script setup>
// Create account → POST /api/auth/register → intri direct în cont.
import { ref } from 'vue'
import { RouterLink, useRouter } from 'vue-router'
import AuthShell from '@/components/app/AuthShell.vue'
import AuthField from '@/components/app/AuthField.vue'
import GoogleButton from '@/components/app/GoogleButton.vue'
import '@/components/app/auth.css'
import { register } from '@/stores/auth'

const router = useRouter()
const username = ref('')
const email = ref('')
const password = ref('')
const busy = ref(false)
const error = ref('')

async function submit() {
  error.value = ''
  if (!username.value.trim() || !email.value.trim() || !password.value) {
    error.value = 'Fill in all three fields.'
    return
  }
  if (password.value.length < 8) {
    error.value = 'Use at least 8 characters for the password.'
    return
  }
  busy.value = true
  try {
    await register(username.value.trim(), email.value.trim(), password.value)
    router.replace('/')
  } catch (err) {
    error.value = err.message || 'Could not create the account.'
  } finally {
    busy.value = false
  }
}
</script>

<template>
  <AuthShell
    eyebrow="JOIN THE ATELIER"
    title="Create account."
    subtitle="Catalogue your wardrobe and get outfits built from what you already own."
  >
    <form class="stack" style="gap: 20px" @submit.prevent="submit">
      <p v-if="error" class="auth-error">{{ error }}</p>
      <AuthField v-model="username" label="NAME" placeholder="Your name" autocomplete="name" maxlength="40" />
      <AuthField v-model="email" label="EMAIL" type="email" placeholder="you@example.com" autocomplete="email" />
      <AuthField v-model="password" label="PASSWORD" type="password" placeholder="At least 8 characters" autocomplete="new-password" />
      <button class="auth-btn" type="submit" :disabled="busy">
        <span v-if="busy" class="spinner small light"></span>
        <span v-else>Create account</span>
      </button>
    </form>
    <GoogleButton text="signup_with" @success="router.replace('/')" @error="(m) => (error = m)" />

    <template #footer>
      <p class="auth-switch">Already have an account? <RouterLink to="/login">Sign in</RouterLink></p>
      <p class="auth-switch"><RouterLink to="/privacy">Privacy</RouterLink></p>
    </template>
  </AuthShell>
</template>
