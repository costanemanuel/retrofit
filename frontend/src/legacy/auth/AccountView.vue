<script setup>
import { ref, computed } from 'vue'
import { useRouter } from 'vue-router'
import '@/assets/styles/forms.css'
import { accountApi } from '@/api'
import { auth, logout, setUser } from '@/stores/auth'
import { DISPLAY_SIZES, displaySize } from '@/lib/displaySize'

const router = useRouter()

const memberSince = computed(() => {
  if (!auth.user?.createdAt) return ''
  return new Date(auth.user.createdAt).toLocaleDateString('en-GB', { month: 'long', year: 'numeric' })
})

// --- Profil ---
const username = ref(auth.user?.username || '')
const profileMsg = ref('')
const profileErr = ref('')
const savingProfile = ref(false)

const saveProfile = async () => {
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
  } catch (err) {
    profileErr.value = err.message
  } finally {
    savingProfile.value = false
  }
}

// --- Parolă ---
const currentPassword = ref('')
const newPassword = ref('')
const confirmPassword = ref('')
const passwordMsg = ref('')
const passwordErr = ref('')
const savingPassword = ref(false)

// Conturile create cu Google nu au parolă: își pot seta una (fără „parola curentă”)
const hasPassword = computed(() => auth.user?.hasPassword !== false)

const changePassword = async () => {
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
    await accountApi.changePassword({
      currentPassword: hasPassword.value ? currentPassword.value : null,
      newPassword: newPassword.value
    })
    const firstPassword = !hasPassword.value
    currentPassword.value = ''
    newPassword.value = ''
    confirmPassword.value = ''
    if (firstPassword) setUser({ ...auth.user, hasPassword: true })
    passwordMsg.value = firstPassword
      ? 'Password set. You can now also sign in with your email.'
      : 'Password changed.'
  } catch (err) {
    passwordErr.value = err.message
  } finally {
    savingPassword.value = false
  }
}

// --- Ștergere cont ---
const showDelete = ref(false)
const deletePassword = ref('')
const deleteErr = ref('')
const deleting = ref(false)

const deleteAccount = async () => {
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
  } catch (err) {
    deleteErr.value = err.message
  } finally {
    deleting.value = false
  }
}

const signOut = () => {
  logout()
  router.push('/')
}
</script>

<template>
  <div class="account-page">
    <header class="account-header">
      <span class="eyebrow">YOUR ACCOUNT</span>
      <h1 class="title">{{ auth.user?.username || 'Account' }}</h1>
      <p class="meta">
        {{ auth.user?.email }}<span v-if="memberSince"> · Member since {{ memberSince }}</span>
        <span v-if="auth.user?.googleLinked" class="badge">Google</span>
      </p>
      <button class="rf-btn rf-btn-ghost signout" type="button" @click="signOut">Sign out</button>
    </header>

    <section class="card">
      <h2 class="card-title">Profile</h2>
      <form class="rf-form" @submit.prevent="saveProfile">
        <p v-if="profileErr" class="rf-error">{{ profileErr }}</p>
        <p v-if="profileMsg" class="rf-success">{{ profileMsg }}</p>
        <label class="rf-field">
          <span class="rf-label">Display name</span>
          <input v-model="username" class="rf-input" type="text" maxlength="40" />
        </label>
        <button class="rf-btn rf-btn-primary" type="submit" :disabled="savingProfile">
          {{ savingProfile ? 'Saving…' : 'Save' }}
        </button>
      </form>
    </section>

    <!-- Display size: cât de mari apar paginile pe acest calculator (se ține minte în browser) -->
    <section class="card">
      <h2 class="card-title">Display size</h2>
      <p class="card-text">How large pages like My Wardrobe, Tips and AI Stylist look on this computer.</p>
      <div class="sizes">
        <button
          v-for="s in DISPLAY_SIZES"
          :key="s.value"
          type="button"
          :class="['size-btn', { on: displaySize === s.value }]"
          @click="displaySize = s.value"
        >
          <span class="size-label">{{ s.label }}</span>
          <span class="size-pct">{{ Math.round(s.zoom * 100) }}%</span>
        </button>
      </div>
    </section>

    <section class="card">
      <h2 class="card-title">Password</h2>
      <p v-if="!hasPassword" class="card-text">
        You signed up with Google. Set a password if you also want to sign in with your email.
      </p>
      <form class="rf-form" @submit.prevent="changePassword">
        <p v-if="passwordErr" class="rf-error">{{ passwordErr }}</p>
        <p v-if="passwordMsg" class="rf-success">{{ passwordMsg }}</p>
        <label v-if="hasPassword" class="rf-field">
          <span class="rf-label">Current password</span>
          <input v-model="currentPassword" class="rf-input" type="password" autocomplete="current-password" />
        </label>
        <label class="rf-field">
          <span class="rf-label">New password</span>
          <input v-model="newPassword" class="rf-input" type="password" autocomplete="new-password" />
        </label>
        <label class="rf-field">
          <span class="rf-label">Confirm new password</span>
          <input v-model="confirmPassword" class="rf-input" type="password" autocomplete="new-password" />
        </label>
        <button class="rf-btn rf-btn-primary" type="submit" :disabled="savingPassword">
          {{ savingPassword ? 'Saving…' : (hasPassword ? 'Change password' : 'Set password') }}
        </button>
      </form>
    </section>

    <section class="card danger">
      <h2 class="card-title">Delete account</h2>
      <p class="card-text">
        This permanently removes your account, every piece in your wardrobe, your outfit journal and your stylist conversations.
      </p>
      <button v-if="!showDelete" class="rf-btn rf-btn-danger" type="button" @click="showDelete = true">
        Delete my account
      </button>
      <form v-else class="rf-form" @submit.prevent="deleteAccount">
        <p v-if="deleteErr" class="rf-error">{{ deleteErr }}</p>
        <label v-if="hasPassword" class="rf-field">
          <span class="rf-label">Confirm with your password</span>
          <input v-model="deletePassword" class="rf-input" type="password" autocomplete="current-password" />
        </label>
        <label v-else class="rf-field">
          <span class="rf-label">Type DELETE to confirm</span>
          <input v-model="deletePassword" class="rf-input" type="text" autocomplete="off" />
        </label>
        <div class="row">
          <button class="rf-btn rf-btn-ghost" type="button" @click="showDelete = false; deletePassword = ''; deleteErr = ''">
            Cancel
          </button>
          <button class="rf-btn rf-btn-danger" type="submit" :disabled="deleting">
            {{ deleting ? 'Deleting…' : 'Delete permanently' }}
          </button>
        </div>
      </form>
    </section>
  </div>
</template>

<style scoped>
.account-page {
  max-width: 40rem;
  margin: 0 auto;
  padding: 3rem 1.25rem 4rem;
}

.account-header {
  position: relative;
  margin-bottom: 2.5rem;
}

.eyebrow {
  font-size: 0.72rem;
  letter-spacing: 0.22em;
  color: var(--brown);
}

.title {
  margin: 0.5rem 0 0;
  font-family: var(--font-serif);
  font-weight: 400;
  font-style: italic;
  font-size: 2.6rem;
  color: var(--green);
  word-break: break-word;
}

.meta {
  margin: 0.5rem 0 0;
  color: var(--ink-soft);
}

.signout {
  margin-top: 1.25rem;
}

.card {
  padding: 1.75rem;
  margin-bottom: 1.25rem;
  background: rgba(255, 255, 255, 0.22);
  border: 1px solid rgba(69, 58, 38, 0.18);
  border-radius: 3px;
}

.card-title {
  margin: 0 0 1.25rem;
  font-family: var(--font-serif);
  font-weight: 400;
  font-size: 1.4rem;
  color: var(--ink);
}

.sizes {
  display: flex;
  gap: 0.75rem;
  flex-wrap: wrap;
}

.size-btn {
  flex: 1;
  min-width: 7rem;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 0.2rem;
  padding: 0.9rem 1rem;
  border: 1px solid rgba(69, 58, 38, 0.25);
  border-radius: 3px;
  background: transparent;
  font: inherit;
  color: var(--ink);
  cursor: pointer;
}

.size-btn.on {
  background: var(--green);
  border-color: var(--green);
  color: #f4eee4;
}

.size-label {
  font-size: 0.85rem;
  letter-spacing: 0.14em;
  text-transform: uppercase;
}

.size-pct {
  font-size: 0.75rem;
  opacity: 0.75;
}

.card-text {
  margin: 0 0 1.25rem;
  line-height: 1.6;
  color: var(--ink-soft);
}

.badge {
  display: inline-block;
  margin-left: 0.5rem;
  padding: 0.1rem 0.5rem;
  font-size: 0.68rem;
  letter-spacing: 0.12em;
  text-transform: uppercase;
  border: 1px solid var(--line);
  border-radius: 999px;
  vertical-align: middle;
}

.danger {
  border-color: rgba(139, 47, 47, 0.25);
}

.row {
  display: flex;
  flex-wrap: wrap;
  gap: 0.75rem;
}

@media (max-width: 600px) {
  .account-page {
    padding-top: 2rem;
  }

  .title {
    font-size: 2rem;
  }

  .card {
    padding: 1.25rem;
  }
}
</style>
