// Starea de autentificare, partajată de toată aplicația.
// Folosire: import { auth, login, logout } from '@/stores/auth'
import { reactive, computed } from 'vue'
import { accountApi, authApi } from '@/api'
import { setUnauthorizedHandler, tokenStorage } from '@/api/http'

const USER_KEY = 'retrofit.user'

const readCachedUser = () => {
  try { return JSON.parse(localStorage.getItem(USER_KEY) || 'null') } catch { return null }
}

export const auth = reactive({
  token: tokenStorage.get(),
  user: readCachedUser()
})

export const isLoggedIn = computed(() => Boolean(auth.token))

const saveSession = ({ token, user }) => {
  auth.token = token
  auth.user = user
  tokenStorage.set(token)
  try { localStorage.setItem(USER_KEY, JSON.stringify(user)) } catch { /* mod privat */ }
}

export const setUser = (user) => {
  auth.user = user
  try { localStorage.setItem(USER_KEY, JSON.stringify(user)) } catch { /* mod privat */ }
}

export async function login(email, password) {
  saveSession(await authApi.login({ email, password }))
}

export async function loginWithGoogle(credential) {
  saveSession(await authApi.google(credential))
}

export async function register(username, email, password) {
  saveSession(await authApi.register({ username, email, password }))
}

let router = null
export const attachRouter = (r) => { router = r }

export function logout({ expired = false } = {}) {
  auth.token = null
  auth.user = null
  tokenStorage.clear()
  try { localStorage.removeItem(USER_KEY) } catch { /* mod privat */ }

  if (router) {
    const current = router.currentRoute.value
    if (current.meta?.requiresAuth) {
      router.push({ name: 'login', query: { redirect: current.fullPath, ...(expired ? { expired: '1' } : {}) } })
    }
  }
}

/** La pornire: verifică dacă token-ul salvat mai e valid și reîmprospătează datele userului. */
export async function refreshUser() {
  if (!auth.token) return
  try {
    setUser(await accountApi.me())
  } catch {
    // 401 e tratat de handler-ul de mai jos; alte erori (server oprit) nu ne deloghează
  }
}

setUnauthorizedHandler(() => logout({ expired: true }))
