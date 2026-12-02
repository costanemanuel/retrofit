<script setup>
// Account — ca în aplicație: profilul pe card verde, rezumatul garderobei, detaliile contului, Sign out.
// În plus pe site (ca înainte): schimbarea numelui, a parolei și ștergerea contului, în secțiuni care se deschid.
import { computed, onMounted, ref } from 'vue'
import { RouterLink, useRouter } from 'vue-router'
import AppIcon from '@/components/app/AppIcon.vue'
import { accountApi, outfitsApi, wardrobeApi } from '@/api'
import { confirmDialog } from '@/lib/dialog'
import { CATEGORIES, itemCategory } from '@/lib/wardrobe'
import { auth, logout, setUser } from '@/stores/auth'

const router = useRouter()
const counts = ref({})
const total = ref(null)
const outfits = ref(null)
const openPanel = ref(null) // 'profile' | 'password' | 'delete'

onMounted(() => {
  wardrobeApi
    .list()
    .then((items) => {
      const next = {}
      for (const i of items) next[itemCategory(i)] = (next[itemCategory(i)] ?? 0) + 1
      counts.value = next
      total.value = items.length
    })
    .catch(() => (total.value = null))
  outfitsApi.list().then((o) => (outfits.value = o.length)).catch(() => (outfits.value = null))
})

const user = computed(() => auth.user || {})
const initials = computed(() =>
  (user.value.username || user.value.email || '?').split(/\s+/).map((p) => p[0]).join('').slice(0, 2).toUpperCase()
)
const hasPassword = computed(() => user.value.hasPassword !== false)
const signInMethod = computed(() =>
  user.value.googleLinked && hasPassword.value ? 'Google + password' : user.value.googleLinked ? 'Google' : 'Email & password'
)
const max = computed(() => Math.max(1, ...Object.values(counts.value)))
const categoriesOwned = computed(() => CATEGORIES.filter((c) => counts.value[c.value]))
const toggle = (p) => (openPanel.value = openPanel.value === p ? null : p)

// --- Nume ---
const username = ref(auth.user?.username || '')
const profileMsg = ref('')
const profileErr = ref('')
const savingProfile = ref(false)
async function saveProfile() {
  profileMsg.value = ''
  profileErr.value = ''
  if (username.value.trim().length < 2) {
    profileErr.value = 'Choose a display name (at least 2 characters).'
    return
  }
  savingProfile.value = true
  try {
    setUser(await accountApi.update({ username: username.value.trim() }))
    profileMsg.value = 'Profile updated.'
  } catch (e) {
    profileErr.value = e.message
  } finally {
    savingProfile.value = false
  }
}

// --- Parolă (conturile Google își pot seta una, fără "parola curentă") ---
const currentPassword = ref('')
const newPassword = ref('')
const confirmPassword = ref('')
const passwordMsg = ref('')
const passwordErr = ref('')
const savingPassword = ref(false)
async function changePassword() {
  passwordMsg.value = ''
  passwordErr.value = ''
  if (newPassword.value.length < 8) {
    passwordErr.value = 'The new password must have at least 8 characters.'
    return
  }
  if (newPassword.value !== confirmPassword.value) {
    passwordErr.value = 'The two new passwords do not match.'
    return
  }
  savingPassword.value = true
  try {
    await accountApi.changePassword({ currentPassword: hasPassword.value ? currentPassword.value : null, newPassword: newPassword.value })
    const first = !hasPassword.value
    currentPassword.value = newPassword.value = confirmPassword.value = ''
    if (first) setUser({ ...auth.user, hasPassword: true })
    passwordMsg.value = first ? 'Password set. You can now also sign in with your email.' : 'Password changed.'
  } catch (e) {
    passwordErr.value = e.message
  } finally {
    savingPassword.value = false
  }
}

// --- Ștergere cont ---
const deletePassword = ref('')
const deleteErr = ref('')
const deleting = ref(false)
async function deleteAccount() {
  deleteErr.value = ''
  if (hasPassword.value && !deletePassword.value) {
    deleteErr.value = 'Enter your password to confirm.'
    return
  }
  if (!hasPassword.value && deletePassword.value.trim().toUpperCase() !== 'DELETE') {
    deleteErr.value = 'Type DELETE to confirm.'
    return
  }
  deleting.value = true
  try {
    await accountApi.deleteAccount(hasPassword.value ? deletePassword.value : null)
    logout()
    router.replace('/')
  } catch (e) {
    deleteErr.value = e.message
  } finally {
    deleting.value = false
  }
}

async function signOut() {
  if (!(await confirmDialog({ title: 'Sign out?', message: 'You will need to sign in again on this device.', confirmLabel: 'Sign out', danger: true }))) return
  logout()
  router.push('/login')
}
</script>

<template>
  <div class="screen">
    <header class="stack" style="gap: 2px">
      <p class="eyebrow">Account</p>
      <h1 class="title-lg">Your atelier</h1>
    </header>

    <div class="layout">
      <div class="col">
        <section class="green-card profile">
          <span class="avatar">{{ initials }}</span>
          <div class="profile-text">
            <p class="kicker light">{{ user.role === 'ADMIN' ? 'Atelier admin' : 'Member' }}</p>
            <span class="name">{{ user.username }}</span>
            <span class="email">{{ user.email }}</span>
          </div>
        </section>

        <div class="stats">
          <div class="card stat"><span class="stat-value">{{ total ?? '—' }}</span><span class="stat-label">Pieces</span></div>
          <div class="card stat"><span class="stat-value">{{ outfits ?? '—' }}</span><span class="stat-label">Outfits logged</span></div>
          <div class="card stat"><span class="stat-value">{{ categoriesOwned.length || '—' }}</span><span class="stat-label">Categories</span></div>
        </div>

        <section v-if="total" class="card block">
          <p class="eyebrow">By category</p>
          <div v-for="c in categoriesOwned" :key="c.value" class="bar-row">
            <AppIcon :name="c.icon" :size="18" color="var(--ink)" />
            <span class="bar-label">{{ c.label }}</span>
            <span class="bar-track"><span class="bar-fill" :style="{ width: `${(counts[c.value] / max) * 100}%` }"></span></span>
            <span class="bar-value">{{ counts[c.value] }}</span>
          </div>
        </section>
      </div>

      <div class="col">
        <div class="link-row static"><AppIcon name="user" :size="20" /><span class="label">Sign-in method</span><span class="value">{{ signInMethod }}</span></div>
        <div class="link-row static"><AppIcon name="check" :size="20" /><span class="label">Role</span><span class="value">{{ user.role }}</span></div>
        <div v-if="user.createdAt" class="link-row static">
          <AppIcon name="calendar" :size="20" /><span class="label">Member since</span><span class="value">{{ new Date(user.createdAt).toLocaleDateString() }}</span>
        </div>

        <button class="link-row" type="button" @click="toggle('profile')">
          <AppIcon name="compose" :size="20" /><span class="label">Display name</span>
          <AppIcon name="chevron-right" :size="18" color="var(--muted)" :style="{ transform: `rotate(${openPanel === 'profile' ? 90 : 0}deg)` }" />
        </button>
        <form v-if="openPanel === 'profile'" class="card panel" @submit.prevent="saveProfile">
          <p v-if="profileErr" class="error-text">{{ profileErr }}</p>
          <p v-if="profileMsg" class="success-text">{{ profileMsg }}</p>
          <span class="input-wrap"><input v-model="username" class="input" maxlength="40" placeholder="Your name" /></span>
          <button class="btn btn-primary" type="submit" :disabled="savingProfile">{{ savingProfile ? 'Saving…' : 'Save' }}</button>
        </form>

        <button class="link-row" type="button" @click="toggle('password')">
          <AppIcon name="sliders" :size="20" /><span class="label">{{ hasPassword ? 'Change password' : 'Set a password' }}</span>
          <AppIcon name="chevron-right" :size="18" color="var(--muted)" :style="{ transform: `rotate(${openPanel === 'password' ? 90 : 0}deg)` }" />
        </button>
        <form v-if="openPanel === 'password'" class="card panel" @submit.prevent="changePassword">
          <p v-if="!hasPassword" class="hint">You signed up with Google. Set a password if you also want to sign in with your email.</p>
          <p v-if="passwordErr" class="error-text">{{ passwordErr }}</p>
          <p v-if="passwordMsg" class="success-text">{{ passwordMsg }}</p>
          <span v-if="hasPassword" class="input-wrap"><input v-model="currentPassword" class="input" type="password" placeholder="Current password" autocomplete="current-password" /></span>
          <span class="input-wrap"><input v-model="newPassword" class="input" type="password" placeholder="New password (8+ characters)" autocomplete="new-password" /></span>
          <span class="input-wrap"><input v-model="confirmPassword" class="input" type="password" placeholder="Confirm new password" autocomplete="new-password" /></span>
          <button class="btn btn-primary" type="submit" :disabled="savingPassword">{{ savingPassword ? 'Saving…' : 'Save password' }}</button>
        </form>

        <RouterLink to="/privacy" class="link-row">
          <AppIcon name="book" :size="20" /><span class="label">Privacy</span>
          <AppIcon name="chevron-right" :size="18" color="var(--muted)" />
        </RouterLink>

        <button class="link-row danger" type="button" @click="signOut">
          <AppIcon name="logout" :size="20" /><span class="label">Sign out</span>
        </button>

        <button class="delete-link" type="button" @click="toggle('delete')">Delete account</button>
        <form v-if="openPanel === 'delete'" class="card panel danger-panel" @submit.prevent="deleteAccount">
          <p class="hint">This permanently deletes your wardrobe, outfit journal and AI conversations.</p>
          <p v-if="deleteErr" class="error-text">{{ deleteErr }}</p>
          <span class="input-wrap">
            <input v-model="deletePassword" class="input" :type="hasPassword ? 'password' : 'text'" :placeholder="hasPassword ? 'Your password' : 'Type DELETE'" />
          </span>
          <button class="btn btn-danger" type="submit" :disabled="deleting">{{ deleting ? 'Deleting…' : 'Delete my account' }}</button>
        </form>
      </div>
    </div>
  </div>
</template>

<style scoped>
.layout { display: flex; flex-direction: column; gap: 18px; }
.col { display: flex; flex-direction: column; gap: 10px; }
.col:first-child { gap: 18px; }
.profile { display: flex; align-items: center; gap: 16px; }
.avatar {
  width: 64px;
  height: 64px;
  flex-shrink: 0;
  border-radius: 50%;
  display: grid;
  place-items: center;
  border: 1px solid rgba(229, 201, 155, 0.5);
  background: rgba(255, 248, 236, 0.08);
  font-family: var(--serif);
  font-style: italic;
  font-size: 24px;
  color: var(--gold-light);
}
.profile-text { flex: 1; min-width: 0; display: flex; flex-direction: column; gap: 2px; }
.name { font-family: var(--serif); font-style: italic; font-weight: 600; font-size: 24px; color: #fff8ec; }
.email { font-size: 13.5px; color: rgba(244, 238, 228, 0.72); overflow: hidden; text-overflow: ellipsis; }
.stats { display: grid; grid-template-columns: repeat(3, 1fr); gap: 10px; }
.stat { display: flex; flex-direction: column; gap: 2px; padding: 14px; }
.stat-value { font-family: var(--serif); font-style: italic; font-size: 28px; color: var(--ink); }
.stat-label { font-size: 12px; color: var(--muted); }
.block { display: flex; flex-direction: column; gap: 12px; }
.bar-row { display: flex; align-items: center; gap: 10px; }
.bar-label { width: 110px; font-size: 13.5px; color: var(--text); white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.bar-track { flex: 1; height: 7px; border-radius: 4px; background: rgba(27, 45, 30, 0.08); overflow: hidden; }
.bar-fill { display: block; height: 7px; border-radius: 4px; background: var(--ink); }
.bar-value { width: 26px; text-align: right; font-weight: 600; font-size: 13px; color: var(--text); }
.link-row.static { cursor: default; }
.link-row.static:hover { border-color: var(--line); }
.panel { display: flex; flex-direction: column; gap: 10px; animation: fadeUp 0.25s ease both; }
.danger-panel { border-color: rgba(154, 52, 38, 0.2); }
.delete-link { align-self: center; margin-top: 8px; border: 0; background: none; font-size: 13px; color: var(--muted); text-decoration: underline; cursor: pointer; }

@media (min-width: 821px) {
  .layout { display: grid; grid-template-columns: 1.1fr 1fr; gap: 28px; align-items: start; }
}
</style>
