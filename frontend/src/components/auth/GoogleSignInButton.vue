<script setup>
// Butonul nostru "Continue with Google", în culorile site-ului.
// La click se deschide fereastra Google, unde userul alege contul.
// Dacă VITE_GOOGLE_CLIENT_ID nu e setat, butonul nu apare deloc.
import { ref, computed, onMounted } from 'vue'
import { loginWithGoogle } from '@/stores/auth'
import { useRedirect, startGoogleRedirect, takeGoogleRedirect } from '@/lib/googleRedirect'

const props = defineProps({
  text: { type: String, default: 'signin_with' } // signin_with | signup_with
})
const emit = defineEmits(['success', 'error'])

const clientId = import.meta.env.VITE_GOOGLE_CLIENT_ID
const ready = ref(false)
const busy = ref(false)
let tokenClient = null
let gotResponse = false

const label = computed(() => (props.text === 'signup_with' ? 'Sign up with Google' : 'Continue with Google'))

let scriptPromise = null
const loadScript = () => {
  if (window.google?.accounts?.oauth2) return Promise.resolve()
  if (!scriptPromise) {
    scriptPromise = new Promise((resolve, reject) => {
      const s = document.createElement('script')
      s.src = 'https://accounts.google.com/gsi/client'
      s.async = true
      s.defer = true
      s.onload = resolve
      s.onerror = () => { scriptPromise = null; reject(new Error('Could not load Google sign-in.')) }
      document.head.appendChild(s)
    })
  }
  return scriptPromise
}

const onToken = async (response) => {
  gotResponse = true
  busy.value = true
  if (response.error) {
    busy.value = false
    if (response.error !== 'access_denied') emit('error', 'Google sign-in was cancelled or failed.')
    return
  }
  try {
    await loginWithGoogle(response.access_token)
    emit('success')
  } catch (err) {
    emit('error', err.message)
  } finally {
    busy.value = false
  }
}

const start = () => {
  if (busy.value) return
  // Pe telefon: mergem cu toată pagina la Google și revenim aici (pop-up-ul nu merge bine pe mobil)
  if (useRedirect()) {
    busy.value = true
    startGoogleRedirect(clientId)
    return
  }
  if (!tokenClient) return
  busy.value = true
  tokenClient.requestAccessToken()
  // Dacă închizi fereastra Google fără să alegi un cont, unele browsere nu ne anunță (politica COOP),
  // iar butonul ar rămâne blocat pe „Connecting…”. Când revii în pagină fără răspuns, îl deblocăm.
  const unlock = () => setTimeout(() => { if (busy.value && !gotResponse) busy.value = false }, 1500)
  gotResponse = false
  window.addEventListener('focus', unlock, { once: true })
  setTimeout(() => { if (busy.value && !gotResponse) busy.value = false }, 60000)
}

onMounted(async () => {
  if (!clientId) return
  // Ne-am întors de la Google (login pe telefon): facem login cu token-ul primit
  const back = takeGoogleRedirect()
  if (back) {
    if (back.token) onToken({ access_token: back.token })
    else if (back.error !== 'access_denied') emit('error', 'Google sign-in was cancelled or failed.')
  }
  if (useRedirect()) { ready.value = true; return } // pe telefon nu avem nevoie de scriptul Google
  try {
    await loadScript()
    tokenClient = window.google.accounts.oauth2.initTokenClient({
      client_id: clientId,
      scope: 'openid email profile',
      prompt: 'select_account',
      callback: onToken,
      error_callback: () => { busy.value = false }
    })
    ready.value = true
  } catch (err) {
    emit('error', err.message)
  }
})
</script>

<template>
  <div v-if="clientId" class="google-block">
    <div class="or"><span>or</span></div>
    <button type="button" class="google-btn" :disabled="!ready || busy" @click="start">
      <svg class="g-logo" viewBox="0 0 48 48" aria-hidden="true">
        <path fill="#EA4335" d="M24 9.5c3.54 0 6.71 1.22 9.21 3.6l6.85-6.85C35.9 2.38 30.47 0 24 0 14.62 0 6.51 5.38 2.56 13.22l7.98 6.19C12.43 13.72 17.74 9.5 24 9.5z" />
        <path fill="#4285F4" d="M46.98 24.55c0-1.57-.15-3.09-.38-4.55H24v9.02h12.94c-.58 2.96-2.26 5.48-4.78 7.18l7.73 6c4.51-4.18 7.09-10.36 7.09-17.65z" />
        <path fill="#FBBC05" d="M10.53 28.59c-.48-1.45-.76-2.99-.76-4.59s.27-3.14.76-4.59l-7.98-6.19C.92 16.46 0 20.12 0 24c0 3.88.92 7.54 2.56 10.78l7.97-6.19z" />
        <path fill="#34A853" d="M24 48c6.48 0 11.93-2.13 15.89-5.81l-7.73-6c-2.15 1.45-4.92 2.3-8.16 2.3-6.26 0-11.57-4.22-13.47-9.91l-7.98 6.19C6.51 42.62 14.62 48 24 48z" />
      </svg>
      <span>{{ busy ? 'Connecting…' : label }}</span>
    </button>
    <p class="google-note">Your Google password stays with Google. We only keep your name and email.</p>
  </div>
</template>

<style scoped>
.google-block {
  display: flex;
  flex-direction: column;
  gap: 1rem;
}

.or {
  display: flex;
  align-items: center;
  gap: 0.9rem;
  font-size: 0.7rem;
  letter-spacing: 0.2em;
  text-transform: uppercase;
  color: rgba(42, 36, 24, 0.55);
}

.or::before,
.or::after {
  content: '';
  flex: 1;
  height: 1px;
  background: var(--line);
}

.google-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 0.75rem;
  width: 100%;
  min-height: 48px;
  padding: 0 1.2rem;
  font-family: var(--font-sans);
  font-size: 0.78rem;
  letter-spacing: 0.16em;
  text-transform: uppercase;
  color: var(--ink-soft);
  background: rgba(255, 250, 240, 0.35);
  border: 1px solid rgba(69, 58, 38, 0.35);
  border-radius: 10px;
  cursor: pointer;
  transition: background-color 0.2s, border-color 0.2s, transform 0.2s;
}

.google-btn:hover:not(:disabled) {
  background: rgba(255, 250, 240, 0.6);
  border-color: rgba(69, 58, 38, 0.6);
  transform: translateY(-1px);
}

.google-btn:disabled {
  opacity: 0.6;
  cursor: default;
}

.g-logo {
  width: 18px;
  height: 18px;
  flex-shrink: 0;
}
.google-note {
  margin: 2px 0 0;
  font-size: 12px;
  line-height: 1.5;
  text-align: center;
  color: #968a7a;
}
</style>
