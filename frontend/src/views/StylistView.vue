<script setup>
// AI Stylist — chatul din aplicație, pe web.
//  - POST /api/ai/chat trimite întrebarea (și poza, dacă e); backend-ul adaugă garderoba + jurnalul în prompt și întreabă Gemini.
//  - Răspunsul vine live, bucată cu bucată, prin WebSocket (STOMP peste SockJS, /user/queue/stylist-stream).
//  - Pe același canal vin și mesajele trimise de pe alt dispozitiv (de ex. din aplicația de pe telefon).
// Telefon: ecran întreg, ca în aplicație (istoricul se deschide dintr-un buton). PC: istoricul stă în stânga.
import { computed, nextTick, onMounted, onUnmounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import SockJS from 'sockjs-client'
import { Client } from '@stomp/stompjs'
import AppIcon from '@/components/app/AppIcon.vue'
import MicButton from '@/components/app/MicButton.vue'
import SpeakButton from '@/components/app/SpeakButton.vue'
import { stopSpeaking } from '@/lib/voice'
import { aiApi } from '@/api'
import { API_BASE } from '@/api/http'
import { photo } from '@/lib/assets'
import { alertDialog, confirmDialog } from '@/lib/dialog'
import { choosePhoto } from '@/lib/photo'
import { auth } from '@/stores/auth'
import { formatAiMessage } from '@/utils/formatAi'

const SUGGESTIONS = [
  'Build me an outfit for a wedding',
  'What should I wear today?',
  'What is missing from my wardrobe?',
  'Which pieces haven\'t I worn lately?'
]

const route = useRoute()
const sessions = ref([])
const sessionId = ref(null) // null = conversație nouă
const messages = ref([])
const input = ref('')
const image = ref(null) // { uri, mimeType, data }
const sending = ref(false)
const loadingHistory = ref(true)
const error = ref('')
const historyOpen = ref(false)
const listEl = ref(null)
const inputEl = ref(null)
const localRequests = new Set()
let stomp = null

const canSend = computed(() => (input.value.trim().length > 0 || !!image.value) && !sending.value)
const isEmpty = computed(() => messages.value.length === 0)

async function scrollToEnd() {
  await nextTick()
  if (listEl.value) listEl.value.scrollTop = listEl.value.scrollHeight
}

// același răspuns poate veni și prin HTTP, și prin WebSocket → fără dubluri
function addMessages(...list) {
  for (const m of list) if (m && !messages.value.some((x) => x.id === m.id)) messages.value.push(m)
}
function upsertSession(s) {
  if (s && !sessions.value.some((x) => x.id === s.id)) sessions.value.unshift(s)
}
const newRequestId = () => window.crypto?.randomUUID?.() || `${Date.now()}-${Math.random().toString(16).slice(2)}`

async function openSession(id) {
  historyOpen.value = false
  error.value = ''
  if (!id) {
    sessionId.value = null
    messages.value = []
    nextTick(() => inputEl.value?.focus())
    return
  }
  loadingHistory.value = true
  try {
    messages.value = await aiApi.messages(id)
    sessionId.value = id
    scrollToEnd()
  } catch (e) {
    error.value = e.message
  } finally {
    loadingHistory.value = false
  }
}

async function deleteSession(s) {
  if (!(await confirmDialog({ title: 'Delete conversation?', message: s.title, confirmLabel: 'Delete', danger: true }))) return
  try {
    await aiApi.deleteSession(s.id)
    sessions.value = sessions.value.filter((x) => x.id !== s.id)
    if (s.id === sessionId.value) openSession(null)
  } catch (e) {
    alertDialog({ title: 'Could not delete', message: e.message || 'Try again.' })
  }
}

async function attachPhoto() {
  const picked = await choosePhoto()
  if (picked) image.value = picked
}

// Mesaj vocal: textul transcris (în orice limbă) se adaugă în căsuță, ca să-l poți verifica înainte de Send
async function onVoiceText(text) {
  error.value = ''
  input.value = input.value.trim() ? `${input.value.trim()} ${text}` : text
  await nextTick()
  autoGrow()
  inputEl.value?.focus()
}

function autoGrow() {
  const el = inputEl.value
  if (!el) return
  el.style.height = 'auto'
  el.style.height = `${Math.min(el.scrollHeight, 140)}px`
}

function onKeydown(e) {
  // Enter trimite, Shift+Enter = rând nou (pe telefon Enter face rând nou, se trimite cu butonul)
  if (e.key === 'Enter' && !e.shiftKey && window.matchMedia('(hover: hover)').matches) {
    e.preventDefault()
    send()
  }
}

async function send(text = input.value) {
  const message = text.trim()
  const img = image.value
  if ((!message && !img) || sending.value) return
  const requestId = newRequestId()
  const tempId = `pending-${requestId}`
  const streamId = `stream-${requestId}`
  error.value = ''
  localRequests.add(requestId)
  messages.value.push({ id: tempId, sender: 'USER', content: message, imageAttached: !!img, localImage: img?.uri })
  messages.value.push({ id: streamId, sender: 'AI', content: '', streaming: true })
  input.value = ''
  image.value = null
  nextTick(autoGrow)
  sending.value = true
  scrollToEnd()

  try {
    const res = await aiApi.chat({
      message,
      sessionId: sessionId.value,
      image: img ? { mimeType: img.mimeType, data: img.data } : null,
      clientRequestId: requestId
    })
    messages.value = messages.value.filter((m) => m.id !== tempId && m.id !== streamId)
    addMessages({ ...res.userMessage, localImage: img?.uri }, res.reply)
    sessionId.value = res.session.id
    upsertSession(res.session)
  } catch (e) {
    messages.value = messages.value.filter((m) => m.id !== tempId && m.id !== streamId)
    input.value = message // îi dăm textul și poza înapoi ca să poată reîncerca
    image.value = img
    error.value = e.message
  } finally {
    sending.value = false
    localRequests.delete(requestId)
    scrollToEnd()
  }
}

function connect() {
  if (!auth.token) return
  stomp = new Client({
    webSocketFactory: () => new SockJS(`${API_BASE}/ws-retrofit`),
    connectHeaders: { Authorization: `Bearer ${auth.token}` },
    reconnectDelay: 10000,
    onConnect: () => {
      stomp.subscribe('/user/queue/stylist-stream', (frame) => {
        const chunk = JSON.parse(frame.body)
        const target = messages.value.find((m) => m.id === `stream-${chunk.clientRequestId}`)
        if (target) {
          target.content += chunk.delta
          scrollToEnd()
        }
      })
      stomp.subscribe('/user/queue/stylist', (frame) => {
        const res = JSON.parse(frame.body)
        if (localRequests.has(res.clientRequestId)) return
        upsertSession(res.session)
        if (res.session?.id === sessionId.value) {
          addMessages(res.userMessage, res.reply)
          scrollToEnd()
        }
      })
    }
  })
  stomp.activate()
}

const formatDate = (iso) => (iso ? new Date(iso).toLocaleDateString(undefined, { day: 'numeric', month: 'short' }) : '')

onMounted(async () => {
  const ask = typeof route.query.ask === 'string' ? route.query.ask : ''
  try {
    sessions.value = await aiApi.sessions()
    // Venit cu o întrebare gata scrisă (de la o piesă / din audit) → conversație nouă; altfel continuăm ultima
    if (sessions.value.length && !ask) await openSession(sessions.value[0].id)
  } catch (e) {
    error.value = e.message
  } finally {
    loadingHistory.value = false
  }
  if (ask) input.value = ask
  nextTick(() => {
    autoGrow()
    if (window.matchMedia('(hover: hover)').matches) inputEl.value?.focus()
  })
  connect()
})

onUnmounted(() => {
  stomp?.deactivate()
  stopSpeaking()
})
</script>

<template>
  <div class="stylist">
    <img class="bg" :src="photo('stylist-right')" alt="" />
    <img class="bg-left" :src="photo('stylist-left')" alt="" />
    <div class="bg-shade"></div>

    <!-- PC: conversațiile în stânga -->
    <aside class="sidebar glass-card">
      <button class="btn btn-primary block" type="button" @click="openSession(null)">
        <AppIcon name="compose" :size="18" />New conversation
      </button>
      <p class="eyebrow">Conversations</p>
      <div class="sessions">
        <p v-if="!sessions.length" class="hint">No conversations yet.</p>
        <div v-for="s in sessions" :key="s.id" :class="['session', { active: s.id === sessionId }]" @click="openSession(s.id)">
          <span class="session-text">
            <span class="session-title">{{ s.title || 'Conversation' }}</span>
            <span class="session-date">{{ formatDate(s.startedAt) }}</span>
          </span>
          <button class="session-del" type="button" aria-label="Delete" @click.stop="deleteSession(s)">
            <AppIcon name="trash" :size="16" />
          </button>
        </div>
      </div>
    </aside>

    <section class="chat">
      <header class="chat-header">
        <span class="avatar"><AppIcon name="sparkle" :size="20" color="var(--gold)" /></span>
        <div class="chat-heading">
          <h1 class="chat-title">Stylist</h1>
          <p class="chat-sub">{{ sending ? 'Writing…' : 'Knows your wardrobe and journal' }}</p>
        </div>
        <button class="icon-btn phone-only" type="button" aria-label="Past conversations" @click="historyOpen = true">
          <AppIcon name="history" :size="20" />
        </button>
        <button class="icon-btn phone-only" type="button" aria-label="New conversation" @click="openSession(null)">
          <AppIcon name="compose" :size="20" />
        </button>
      </header>

      <div ref="listEl" class="messages">
        <div v-if="loadingHistory && isEmpty" class="spinner"></div>

        <div v-else-if="isEmpty" class="welcome">
          <span class="welcome-badge"><AppIcon name="sparkle" :size="30" color="var(--gold)" /></span>
          <h2 class="welcome-title">Your private fitting room</h2>
          <p class="welcome-text">
            I know your wardrobe and your outfit journal. Ask for an outfit, send a photo of a look or of a piece you want to buy,
            or ask anything about style. Poți să-mi scrii și în română.
          </p>
          <div class="suggestions">
            <button v-for="s in SUGGESTIONS" :key="s" type="button" class="suggestion" @click="send(s)">
              <span>{{ s }}</span>
              <AppIcon name="send" :size="16" color="var(--muted)" />
            </button>
          </div>
        </div>

        <template v-else>
          <div v-for="m in messages" :key="m.id" :class="['row', m.sender === 'USER' ? 'mine' : 'ai']">
            <div :class="['bubble', m.sender === 'USER' ? 'bubble-mine' : 'bubble-ai']">
              <img v-if="m.localImage" :src="m.localImage" alt="" class="bubble-img" />
              <span v-else-if="m.imageAttached" class="photo-chip"><AppIcon name="image" :size="14" />Photo attached</span>
              <span v-if="m.streaming && !m.content" class="waiting"><span class="spinner small"></span>Looking through your wardrobe…</span>
              <p v-else-if="m.sender === 'USER' && m.content" class="mine-text">{{ m.content }}</p>
              <div v-else-if="m.content" class="md" v-html="formatAiMessage(m.content)"></div>
              <SpeakButton v-if="m.sender !== 'USER' && m.content && !m.streaming" :id="m.id" :text="m.content" />
            </div>
          </div>
        </template>
      </div>

      <div class="composer-wrap">
        <p v-if="error" class="error-text">{{ error }}</p>
        <div v-if="image" class="attached">
          <img :src="image.uri" alt="" />
          <span>Photo attached</span>
          <button type="button" aria-label="Remove photo" @click="image = null"><AppIcon name="close" :size="18" color="var(--muted)" /></button>
        </div>
        <div class="composer">
          <button class="composer-icon" type="button" aria-label="Add a photo" @click="attachPhoto">
            <AppIcon name="camera" :size="22" />
          </button>
          <textarea
            ref="inputEl"
            v-model="input"
            rows="1"
            maxlength="4000"
            placeholder="Ask about any outfit…"
            @input="autoGrow"
            @keydown="onKeydown"
          ></textarea>
          <MicButton :disabled="sending" class="composer-mic" @text="onVoiceText" @error="(msg) => (error = msg)" />
          <button class="send" type="button" :disabled="!canSend" aria-label="Send" @click="send()">
            <span v-if="sending" class="spinner small light"></span>
            <AppIcon v-else name="send" :size="20" />
          </button>
        </div>
      </div>
    </section>

    <!-- Telefon: conversațiile într-un panou de jos -->
    <Transition name="sheet">
      <div v-if="historyOpen" class="overlay" @click.self="historyOpen = false">
        <div class="sheet">
          <span class="handle"></span>
          <h2 class="title-md">Conversations</h2>
          <div class="sessions">
            <p v-if="!sessions.length" class="hint">No conversations yet.</p>
            <div v-for="s in sessions" :key="s.id" :class="['session', { active: s.id === sessionId }]" @click="openSession(s.id)">
              <span class="session-text">
                <span class="session-title">{{ s.title || 'Conversation' }}</span>
                <span class="session-date">{{ formatDate(s.startedAt) }}</span>
              </span>
              <button class="session-del" type="button" aria-label="Delete" @click.stop="deleteSession(s)">
                <AppIcon name="trash" :size="18" />
              </button>
            </div>
          </div>
        </div>
      </div>
    </Transition>
  </div>
</template>

<style scoped>
.stylist {
  position: relative;
  height: 100vh;
  height: 100dvh;
  display: flex;
  overflow: hidden;
  background: var(--bg);
}
.bg { position: absolute; inset: 0; width: 100%; height: 100%; object-fit: cover; object-position: top; }
.bg-left { display: none; }
.bg-shade { position: absolute; inset: 0; background: linear-gradient(rgba(244, 238, 228, 0.55), rgba(244, 238, 228, 0.78) 45%, rgba(244, 238, 228, 0.93)); }

.sidebar { display: none; }
.chat { position: relative; flex: 1; min-width: 0; display: flex; flex-direction: column; }

.chat-header {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: calc(10px + env(safe-area-inset-top)) var(--page-x) 12px;
  background: rgba(244, 238, 228, 0.82);
  -webkit-backdrop-filter: blur(14px);
  backdrop-filter: blur(14px);
  border-bottom: 1px solid rgba(255, 255, 255, 0.6);
}
.avatar { width: 42px; height: 42px; border-radius: 50%; background: var(--ink); display: grid; place-items: center; flex-shrink: 0; }
.chat-heading { flex: 1; min-width: 0; }
.chat-title { margin: 0; font-family: var(--serif); font-style: italic; font-weight: 400; font-size: 24px; line-height: 1.25; color: var(--ink); }
.chat-sub { margin: 0; font-size: 12.5px; color: var(--muted); }

.messages { flex: 1; overflow-y: auto; padding: 20px var(--page-x); display: flex; flex-direction: column; gap: 14px; }

.welcome { margin: auto; max-width: 520px; display: flex; flex-direction: column; align-items: center; gap: 10px; padding: 0 8px; text-align: center; }
.welcome-badge { width: 64px; height: 64px; border-radius: 50%; background: var(--ink); display: grid; place-items: center; margin-bottom: 6px; }
.welcome-title { margin: 0; font-family: var(--serif); font-style: italic; font-weight: 400; font-size: 26px; color: var(--ink); }
.welcome-text { margin: 0; font-size: 14px; line-height: 1.5; color: var(--muted); }
.suggestions { align-self: stretch; display: flex; flex-direction: column; gap: 8px; margin-top: 8px; }
.suggestion {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  padding: 13px 16px;
  border-radius: 14px;
  background: rgba(251, 248, 243, 0.88);
  border: 1px solid rgba(255, 255, 255, 0.8);
  font-weight: 500;
  font-size: 14px;
  color: var(--ink);
  text-align: left;
  cursor: pointer;
  transition: background-color 0.15s;
}
.suggestion:hover { background: #fff; }

.row { display: flex; }
.row.mine { justify-content: flex-end; }
.bubble { max-width: 86%; border-radius: 20px; padding: 11px 15px; display: flex; flex-direction: column; gap: 8px; animation: fadeUp 0.25s ease both; }
.bubble-mine { background: var(--ink); color: var(--on-ink); border-bottom-right-radius: 6px; }
.bubble-ai { background: rgba(251, 248, 243, 0.92); border: 1px solid rgba(255, 255, 255, 0.8); border-bottom-left-radius: 6px; box-shadow: 0 4px 14px rgba(58, 46, 28, 0.08); }
.mine-text { margin: 0; font-size: 15px; line-height: 1.45; white-space: pre-wrap; word-break: break-word; }
.bubble-img { width: 200px; height: 200px; object-fit: cover; border-radius: 14px; }
.photo-chip { display: inline-flex; align-items: center; gap: 6px; font-weight: 500; font-size: 12.5px; opacity: 0.8; }
.waiting { display: inline-flex; align-items: center; gap: 8px; font-size: 14px; color: var(--muted); }
.md { font-size: 15px; line-height: 1.55; color: var(--text); word-break: break-word; }
.md :deep(p) { margin: 0 0 8px; }
.md :deep(p:last-child) { margin-bottom: 0; }
.md :deep(h4) { margin: 10px 0 4px; font-family: var(--serif); font-style: italic; font-weight: 600; font-size: 17px; color: var(--ink); }
.md :deep(ul), .md :deep(ol) { margin: 4px 0 8px; padding-left: 20px; }
.md :deep(li) { margin: 3px 0; }
.md :deep(b) { color: var(--ink); }
.md :deep(code) { font-size: 13px; background: rgba(27, 45, 30, 0.06); padding: 1px 5px; border-radius: 5px; }

.composer-wrap { padding: 8px 12px calc(var(--tabbar-space) - 14px); display: flex; flex-direction: column; gap: 8px; }
.attached { display: flex; align-items: center; gap: 10px; padding: 8px; border-radius: 14px; background: var(--surface); border: 1px solid var(--line); }
.attached img { width: 44px; height: 44px; border-radius: 10px; object-fit: cover; }
.attached span { flex: 1; font-weight: 500; font-size: 13px; color: var(--ink); }
.attached button { border: 0; background: none; cursor: pointer; display: grid; }
.composer {
  display: flex;
  align-items: flex-end;
  gap: 6px;
  padding: 5px;
  border-radius: 26px;
  background: rgba(251, 248, 243, 0.94);
  border: 1px solid rgba(255, 255, 255, 0.85);
  box-shadow: 0 6px 18px rgba(58, 46, 28, 0.12);
}
.composer-mic { height: 42px; color: var(--ink); }
.composer-icon { width: 42px; height: 42px; flex-shrink: 0; border: 0; background: none; color: var(--ink); display: grid; place-items: center; cursor: pointer; }
.composer textarea {
  flex: 1;
  min-width: 0;
  min-height: 42px;
  max-height: 140px;
  border: 0;
  outline: 0;
  resize: none;
  background: transparent;
  padding: 11px 0;
  font-family: var(--sans);
  font-size: 15px;
  line-height: 1.35;
  color: var(--text);
}
.composer textarea::placeholder { color: rgba(74, 64, 51, 0.4); }
.send { width: 42px; height: 42px; flex-shrink: 0; border: 0; border-radius: 50%; background: var(--ink); color: var(--on-ink); display: grid; place-items: center; cursor: pointer; }
.send:disabled { opacity: 0.35; cursor: default; }

.overlay { position: fixed; inset: 0; z-index: 120; display: flex; align-items: flex-end; background: rgba(20, 16, 10, 0.35); }
.sheet {
  width: 100%;
  max-height: 75vh;
  display: flex;
  flex-direction: column;
  gap: 12px;
  padding: 10px var(--page-x) calc(16px + env(safe-area-inset-bottom));
  border-radius: 26px 26px 0 0;
  background: var(--bg);
}
.handle { align-self: center; width: 40px; height: 4px; border-radius: 2px; background: var(--line-strong); }
.sessions { display: flex; flex-direction: column; gap: 2px; overflow-y: auto; }
.session { display: flex; align-items: center; gap: 12px; padding: 12px; border-radius: 12px; cursor: pointer; transition: background-color 0.15s; }
.session:hover { background: rgba(27, 45, 30, 0.04); }
.session.active { background: var(--surface-alt); }
.session-text { flex: 1; min-width: 0; display: flex; flex-direction: column; }
.session-title { font-weight: 500; font-size: 15px; color: var(--ink); white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.session-date { font-size: 12px; color: var(--muted); margin-top: 2px; }
.session-del { border: 0; background: none; color: var(--muted); cursor: pointer; display: grid; padding: 4px; }
.session-del:hover { color: var(--danger); }
.sheet-enter-active, .sheet-leave-active { transition: opacity 0.2s; }
.sheet-enter-active .sheet, .sheet-leave-active .sheet { transition: transform 0.25s ease; }
.sheet-enter-from, .sheet-leave-to { opacity: 0; }
.sheet-enter-from .sheet, .sheet-leave-to .sheet { transform: translateY(40px); }

@media (min-width: 821px) {
  .stylist { height: calc(100vh - var(--topbar-h)); padding: 24px 36px; gap: 22px; max-width: 1400px; margin: 0 auto; background: transparent; }
  .bg, .bg-left { position: fixed; top: var(--topbar-h); height: calc(100vh - var(--topbar-h)); width: 34vw; object-fit: cover; }
  .bg { left: auto; right: 0; }
  .bg-left { display: block; left: 0; }
  .bg-shade { position: fixed; top: var(--topbar-h); background: linear-gradient(90deg, rgba(244, 238, 228, 0.6), rgba(244, 238, 228, 0.97) 30%, rgba(244, 238, 228, 0.97) 70%, rgba(244, 238, 228, 0.6)); }
  .sidebar { position: relative; display: flex; flex-direction: column; gap: 14px; width: 290px; flex-shrink: 0; }
  .sidebar .sessions { flex: 1; }
  .chat { border-radius: 26px; overflow: hidden; background: rgba(251, 248, 243, 0.55); border: 1px solid rgba(255, 255, 255, 0.75); box-shadow: 0 14px 40px rgba(58, 46, 28, 0.12); -webkit-backdrop-filter: blur(10px); backdrop-filter: blur(10px); }
  .chat-header { padding: 16px 24px; }
  .phone-only { display: none; }
  .messages { padding: 24px 28px; }
  .bubble { max-width: 74%; }
  .composer-wrap { padding: 10px 20px 20px; }
}
</style>
