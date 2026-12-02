<script setup>
// Forgot password (telefon), pasul 2: pagina din link-ul primit pe email (/reset-password?token=...).
import { ref } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import AuthShell from '@/components/app/AuthShell.vue'
import AuthField from '@/components/app/AuthField.vue'
import '@/components/app/auth.css'
import { authApi } from '@/api'

const route = useRoute()
const token = typeof route.query.token === 'string' ? route.query.token : ''
const password = ref('')
const confirm = ref('')
const error = ref(token ? '' : 'This link is incomplete. Open it again from the email, or ask for a new one.')
const done = ref(false)
const busy = ref(false)

async function submit() {
  if (!token) return
  error.value = ''
  if (password.value.length < 8) {
    error.value = 'The password must have at least 8 characters.'
    return
  }
  if (password.value !== confirm.value) {
    error.value = 'The two passwords do not match.'
    return
  }
  busy.value = true
  try {
    await authApi.resetPassword(token, password.value)
    done.value = true
  } catch (err) {
    error.value = err.message || 'Could not change the password.'
  } finally {
    busy.value = false
  }
}
</script>

<template>
  <AuthShell eyebrow="NEW PASSWORD" title="Choose a new one." subtitle="At least 8 characters. You'll use it to sign in from now on.">
    <div v-if="done" class="stack" style="gap: 20px">
      <p class="auth-note">Your password was changed. You can sign in now.</p>
      <RouterLink to="/login" class="auth-btn">Sign in</RouterLink>
    </div>

    <form v-else class="stack" style="gap: 20px" @submit.prevent="submit">
      <p v-if="error" class="auth-error">{{ error }}</p>
      <AuthField v-model="password" label="NEW PASSWORD" type="password" placeholder="At least 8 characters" autocomplete="new-password" />
      <AuthField v-model="confirm" label="CONFIRM PASSWORD" type="password" placeholder="Type it again" autocomplete="new-password" />
      <button class="auth-btn" type="submit" :disabled="busy || !token">
        <span v-if="busy" class="spinner small light"></span>
        <span v-else>Save new password</span>
      </button>
    </form>

    <template #footer>
      <p class="auth-switch">Link expired? <RouterLink to="/forgot-password">Ask for a new one</RouterLink></p>
    </template>
  </AuthShell>
</template>
