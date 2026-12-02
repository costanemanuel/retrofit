<script setup>
import { ref, computed, nextTick, onMounted, onUnmounted } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import SockJS from 'sockjs-client'
import { Client } from '@stomp/stompjs'

import { aiApi } from '@/api'
import MicButton from '@/components/app/MicButton.vue'
import SpeakButton from '@/components/app/SpeakButton.vue'
import { stopSpeaking } from '@/lib/voice'
import { API_BASE } from '@/api/http'
import { auth } from '@/stores/auth'
import { formatAiMessage } from '@/utils/formatAi'
import imgLeft from '@/assets/images/stylist/aiphoto1.jpg'
import imgRight from '@/assets/images/stylist/aiphoto2.jpg'

const route = useRoute()

const WELCOME = {
  id: 'welcome',
  sender: 'AI',
  content: 'Welcome to your private fitting room. I know your wardrobe and your outfit journal — ask me for an outfit, send me a **photo** of a look or a piece you want to buy, or ask me anything else. *(Poți să-mi scrii și în română.)*'
}

// Sugestii rapide afișate la o conversație nouă
const SUGGESTIONS = [
  'Build me an outfit for a wedding',
  'What should I wear today?',
  'What is missing from my wardrobe?',
  'Which pieces haven\'t I worn lately?',
  'Explain the rule of two-thirds'
]

const MAX_IMAGE_SIDE = 1280 // pozele mari se micșorează înainte de trimitere

const sessions = ref([])            // conversațiile anterioare
const currentSessionId = ref(null)  // null = conversație nouă, încă nesalvată
const messages = ref([WELCOME])
const userInput = ref('')
const attachedImage = ref(null)     // { mimeType, data, previewUrl }
const isTyping = ref(false)
const loadingHistory = ref(true)
const errorText = ref('')
const remainingToday = ref(null)
const chatContainer = ref(null)
const inputRef = ref(null)
const fileInput = ref(null)
let stompClient = null
const localRequests = new Set()     // cererile trimise din tab-ul ăsta

const canSend = computed(() => (userInput.value.trim().length > 0 || attachedImage.value) && !isTyping.value)
const isNewConversation = computed(() => messages.value.length === 1 && messages.value[0].id === 'welcome')
const streamingMessage = computed(() => messages.value.find(m => m.streaming))

const scrollToBottom = async () => {
  await nextTick()
  if (chatContainer.value) chatContainer.value.scrollTop = chatContainer.value.scrollHeight
}

/** Adaugă mesaje evitând dublurile (același răspuns poate veni și prin HTTP, și prin WebSocket). */
const addMessages = (...list) => {
  for (const m of list) {
    if (m && !messages.value.some(existing => existing.id === m.id)) messages.value.push(m)
  }
}

const upsertSession = (session) => {
  if (!session) return
  if (!sessions.value.some(s => s.id === session.id)) sessions.value.unshift(session)
}

const newRequestId = () =>
  (window.crypto?.randomUUID?.() || `${Date.now()}-${Math.random().toString(16).slice(2)}`)

// ------------------------------------------------------------------ istoric

const openSession = async (sessionId) => {
  errorText.value = ''
  if (!sessionId) {
    currentSessionId.value = null
    messages.value = [WELCOME]
    inputRef.value?.focus()
    return
  }
  loadingHistory.value = true
  try {
    const history = await aiApi.messages(sessionId)
    currentSessionId.value = sessionId
    messages.value = history.length ? history : [WELCOME]
    scrollToBottom()
  } catch (err) {
    errorText.value = err.message
  } finally {
    loadingHistory.value = false
  }
}

const onSelectSession = (event) => {
  const value = event.target.value
  openSession(value ? Number(value) : null)
}

const deleteCurrentSession = async () => {
  if (!currentSessionId.value) return
  if (!window.confirm('Delete this conversation?')) return
  try {
    await aiApi.deleteSession(currentSessionId.value)
    sessions.value = sessions.value.filter(s => s.id !== currentSessionId.value)
    openSession(null)
  } catch (err) {
    errorText.value = err.message
  }
}

const loadInitial = async () => {
  try {
    const [list, quota] = await Promise.all([aiApi.sessions(), aiApi.quota()])
    sessions.value = list
    remainingToday.value = quota.remainingToday
    // Venit din garderobă cu o piesă anume → conversație nouă; altfel continuăm ultima conversație
    if (list.length && !route.query.garment) {
      await openSession(list[0].id)
    }
  } catch (err) {
    errorText.value = err.message
  } finally {
    loadingHistory.value = false
  }
}

// ------------------------------------------------------------------ poze

const pickImage = () => fileInput.value?.click()

/** Micșorează poza (max 1280px) și o transformă în JPEG Base64, ca să se trimită repede. */
const prepareImage = (file) => new Promise((resolve, reject) => {
  const url = URL.createObjectURL(file)
  const img = new Image()
  img.onload = () => {
    const scale = Math.min(1, MAX_IMAGE_SIDE / Math.max(img.width, img.height))
    const canvas = document.createElement('canvas')
    canvas.width = Math.round(img.width * scale)
    canvas.height = Math.round(img.height * scale)
    canvas.getContext('2d').drawImage(img, 0, 0, canvas.width, canvas.height)
    URL.revokeObjectURL(url)
    const dataUrl = canvas.toDataURL('image/jpeg', 0.85)
    resolve({ mimeType: 'image/jpeg', data: dataUrl.split(',')[1], previewUrl: dataUrl })
  }
  img.onerror = () => {
    URL.revokeObjectURL(url)
    reject(new Error('This file could not be read as an image.'))
  }
  img.src = url
})

const onFileChosen = async (event) => {
  const file = event.target.files?.[0]
  event.target.value = '' // permite alegerea aceleiași poze din nou
  if (!file) return
  if (!file.type.startsWith('image/')) {
    errorText.value = 'Please choose an image (JPG, PNG or WEBP).'
    return
  }
  try {
    errorText.value = ''
    attachedImage.value = await prepareImage(file)
    inputRef.value?.focus()
  } catch (err) {
    errorText.value = err.message
  }
}

const removeImage = () => { attachedImage.value = null }

// ------------------------------------------------------------------ trimitere

// Mesaj vocal: textul transcris (în orice limbă) se adaugă în căsuță, ca să-l poți verifica înainte de Send
const onVoiceText = async (text) => {
  errorText.value = ''
  userInput.value = userInput.value.trim() ? `${userInput.value.trim()} ${text}` : text
  await nextTick()
  autoGrow()
  inputRef.value?.focus()
}

const autoGrow = () => {
  const el = inputRef.value
  if (!el) return
  el.style.height = 'auto'
  el.style.height = `${Math.min(el.scrollHeight, 160)}px`
}

const onKeydown = (event) => {
  // Enter trimite, Shift+Enter face rând nou
  if (event.key === 'Enter' && !event.shiftKey) {
    event.preventDefault()
    sendMessage()
  }
}

const useSuggestion = (text) => {
  userInput.value = text
  sendMessage()
}

const sendMessage = async () => {
  if (!canSend.value) return
  const text = userInput.value.trim()
  const image = attachedImage.value
  const requestId = newRequestId()
  errorText.value = ''
  localRequests.add(requestId)

  const tempId = `pending-${requestId}`
  const streamId = `stream-${requestId}`
  messages.value = messages.value.filter(m => m.id !== 'welcome')
  messages.value.push({ id: tempId, sender: 'USER', content: text, imageAttached: !!image, localImage: image?.previewUrl })
  messages.value.push({ id: streamId, sender: 'AI', content: '', streaming: true })
  userInput.value = ''
  attachedImage.value = null
  nextTick(autoGrow)
  isTyping.value = true
  scrollToBottom()

  try {
    const res = await aiApi.chat({
      message: text,
      sessionId: currentSessionId.value,
      image: image ? { mimeType: image.mimeType, data: image.data } : null,
      clientRequestId: requestId
    })
    messages.value = messages.value.filter(m => m.id !== tempId && m.id !== streamId)
    addMessages({ ...res.userMessage, localImage: image?.previewUrl }, res.reply)
    currentSessionId.value = res.session.id
    upsertSession(res.session)
    remainingToday.value = res.remainingToday
  } catch (err) {
    messages.value = messages.value.filter(m => m.id !== tempId && m.id !== streamId)
    if (!messages.value.length) messages.value = [WELCOME]
    userInput.value = text // îi dăm textul și poza înapoi ca să poată reîncerca
    attachedImage.value = image
    errorText.value = err.message
  } finally {
    isTyping.value = false
    localRequests.delete(requestId)
    scrollToBottom()
  }
}

// ------------------------------------------------------------------ WebSocket (text live + sincronizare între dispozitive)

const connectWebSocket = () => {
  if (!auth.token) return
  stompClient = new Client({
    webSocketFactory: () => new SockJS(`${API_BASE}/ws-retrofit`),
    connectHeaders: { Authorization: `Bearer ${auth.token}` },
    reconnectDelay: 10000,
    onConnect: () => {
      // Bucățile de text, pe măsură ce AI-ul scrie
      stompClient.subscribe('/user/queue/stylist-stream', (frame) => {
        const chunk = JSON.parse(frame.body)
        const target = messages.value.find(m => m.id === `stream-${chunk.clientRequestId}`)
        if (target) {
          target.content += chunk.delta
          scrollToBottom()
        }
      })
      // Răspunsul complet: îl folosim doar pentru mesajele trimise de pe alt dispozitiv
      stompClient.subscribe('/user/queue/stylist', (frame) => {
        const res = JSON.parse(frame.body)
        if (localRequests.has(res.clientRequestId)) return // îl tratează deja sendMessage
        upsertSession(res.session)
        remainingToday.value = res.remainingToday
        if (res.session?.id === currentSessionId.value) {
          addMessages(res.userMessage, res.reply)
          scrollToBottom()
        }
      })
    },
    onStompError: (frame) => console.warn('WebSocket error:', frame.headers?.message)
  })
  stompClient.activate()
}

const formatDate = (iso) =>
  iso ? new Date(iso).toLocaleDateString('en-GB', { day: 'numeric', month: 'short' }) : ''

onMounted(async () => {
  if (typeof route.query.garment === 'string' && route.query.garment) {
    userInput.value = `What should I wear with my ${route.query.garment}?`
  }
  await loadInitial()
  scrollToBottom()
  connectWebSocket()
  inputRef.value?.focus()
  nextTick(autoGrow)
})

onUnmounted(() => {
  stopSpeaking()
  if (stompClient) stompClient.deactivate()
})
</script>

<template>
  <div class="stylist-page">

    <!-- Imaginile de fundal, lipite spate-în-spate -->
    <div class="background-images">
      <div class="side-image side-left">
        <img :src="imgLeft" alt="" />
      </div>
      <div class="side-image side-right">
        <img :src="imgRight" alt="" />
      </div>
    </div>

    <!-- Stratul de textură -->
    <div class="grain" aria-hidden="true"></div>

    <!-- Fereastra CENTRALĂ de Chat plutește deasupra -->
    <div class="chat-wrapper">
      <header class="chat-header">
        <RouterLink to="/wardrobe" class="back-link">&larr; MY WARDROBE</RouterLink>
        <div class="stylist-info">
          <h1 class="stylist-title">RetroFit Stylist</h1>
          <p class="stylist-status">
            Always elegant.
          </p>
        </div>
      </header>

      <!-- Bara de conversații -->
      <div class="session-bar">
        <select class="session-select" :value="currentSessionId ?? ''" aria-label="Conversation" @change="onSelectSession">
          <option value="">New conversation</option>
          <option v-for="s in sessions" :key="s.id" :value="s.id">
            {{ formatDate(s.startedAt) }} — {{ s.title }}
          </option>
        </select>
        <button v-if="currentSessionId" type="button" class="session-btn" @click="openSession(null)">NEW</button>
        <button v-if="currentSessionId" type="button" class="session-btn session-btn-muted" @click="deleteCurrentSession">DELETE</button>
      </div>

      <main ref="chatContainer" class="chat-window">
        <p v-if="loadingHistory" class="chat-note">Loading your conversation…</p>
        <template v-else>
          <template v-for="msg in messages" :key="msg.id">
            <!-- Bula goală de răspuns: arătăm cele trei puncte până vine primul cuvânt -->
            <div v-if="msg.streaming && !msg.content" class="message-row row-ai">
              <div class="message-bubble bubble-ai typing-bubble">
                <span class="dot"></span>
                <span class="dot"></span>
                <span class="dot"></span>
              </div>
            </div>

            <div v-else :class="['message-row', msg.sender === 'AI' ? 'row-ai' : 'row-user']">
              <div :class="['message-bubble', msg.sender === 'AI' ? 'bubble-ai' : 'bubble-user']">
                <span class="sender-label">{{ msg.sender === 'AI' ? 'ADVISOR' : 'YOU' }}</span>

                <img v-if="msg.localImage" :src="msg.localImage" class="msg-photo" alt="Attached photo" />
                <span v-else-if="msg.imageAttached" class="photo-chip">📷 Photo attached</span>

                <!-- formatAiMessage face escape la tot textul înainte să adauge HTML, deci v-html e sigur aici -->
                <div
                  v-if="msg.sender === 'AI'"
                  :class="['message-text', 'md', { 'is-streaming': msg.streaming }]"
                  v-html="formatAiMessage(msg.content)"
                ></div>
                <p v-else-if="msg.content" class="message-text">{{ msg.content }}</p>
                <SpeakButton v-if="msg.sender === 'AI' && msg.content && !msg.streaming" :id="msg.id" :text="msg.content" />
              </div>
            </div>
          </template>

          <!-- Sugestii rapide la o conversație nouă -->
          <div v-if="isNewConversation" class="suggestions">
            <button v-for="s in SUGGESTIONS" :key="s" type="button" class="suggestion" @click="useSuggestion(s)">
              {{ s }}
            </button>
          </div>
        </template>

        <div v-if="isTyping && !streamingMessage" class="message-row row-ai">
          <div class="message-bubble bubble-ai typing-bubble">
            <span class="dot"></span>
            <span class="dot"></span>
            <span class="dot"></span>
          </div>
        </div>
      </main>

      <footer class="chat-input-area">
        <p v-if="errorText" class="chat-error" role="alert">{{ errorText }}</p>

        <!-- Poza atașată, înainte de trimitere -->
        <div v-if="attachedImage" class="attach-preview">
          <img :src="attachedImage.previewUrl" alt="Photo to send" />
          <span>Photo ready to send</span>
          <button type="button" class="attach-remove" aria-label="Remove photo" @click="removeImage">×</button>
        </div>

        <form class="input-box" @submit.prevent="sendMessage">
          <input ref="fileInput" type="file" accept="image/jpeg,image/png,image/webp" hidden @change="onFileChosen" />
          <button type="button" class="attach-btn" :disabled="isTyping" aria-label="Attach a photo" title="Attach a photo" @click="pickImage">
            <svg viewBox="0 0 24 24" width="20" height="20" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
              <path d="M4 7h3l2-3h6l2 3h3a1 1 0 0 1 1 1v11a1 1 0 0 1-1 1H4a1 1 0 0 1-1-1V8a1 1 0 0 1 1-1z" />
              <circle cx="12" cy="13" r="4" />
            </svg>
          </button>
          <textarea
            ref="inputRef"
            v-model="userInput"
            rows="1"
            maxlength="4000"
            placeholder="Ask anything, describe the occasion or send a photo…"
            class="chat-input"
            :disabled="isTyping"
            @input="autoGrow"
            @keydown="onKeydown"
          ></textarea>
          <MicButton :disabled="isTyping" class="mic-pc" @text="onVoiceText" @error="(m) => (errorText = m)" />
          <button type="submit" class="send-btn" :disabled="!canSend">SEND</button>
        </form>
      </footer>
    </div>
  </div>
</template>

<style scoped>
.stylist-page {
  --chat-bg: #e7dac5;
  --chat-green: #1B2D1E;
  --chat-brown: #453A26;
  --chat-line: rgba(69, 58, 38, 0.15);

  width: 100%;
  /* Ocupă exact spațiul de sub meniu (zona de conținut din App.vue) */
  height: 100%;
  min-height: 520px;

  position: relative;
  background-color: var(--chat-bg);
  box-sizing: border-box;
  overflow: hidden !important;
}

.grain {
  position: absolute;
  inset: 0;
  pointer-events: none;
  z-index: 2;
  opacity: 0.035;
  background-image: url("data:image/svg+xml,%3Csvg viewBox='0 0 200 200' xmlns='http://www.w3.org/2000/svg'%3E%3Cfilter id='noiseFilter'%3E%3CfeTurbulence type='fractalNoise' baseFrequency='0.85' numOctaves='3' stitchTiles='stitch'/%3E%3C/filter%3E%3Crect width='100%25' height='100%25' filter='url(%23noiseFilter)'/%3E%3C/svg%3E");
}

.background-images {
  position: absolute;
  inset: 0;
  display: flex;
  justify-content: space-between;
  z-index: 1;
}

.side-image {
  flex: 1;
  height: 100%;
  position: relative;
  overflow: hidden;
}

.side-left::after {
  content: '';
  position: absolute;
  top: 0;
  bottom: 0;
  right: 0;
  width: 25%;
  background: linear-gradient(to right, transparent, rgba(231, 218, 197, 0.55));
}

.side-right::before {
  content: '';
  position: absolute;
  top: 0;
  bottom: 0;
  left: 0;
  width: 25%;
  z-index: 1;
  background: linear-gradient(to left, transparent, rgba(231, 218, 197, 0.55));
}

.side-image img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  filter: brightness(0.92) contrast(1.05);
}

/* Pozele sunt verticale, deci le mărim puțin și le împingem spre margini,
   ca siluetele să nu stea sub fereastra de chat. Schimbă procentele din translateX ca să le muți. */
.side-left img {
  object-position: 50% 20%;
  transform: scale(1.04) translateX(-4%);
}

.side-right img {
  object-position: 50% 20%;
  transform: scale(1.04) translateX(4%);
}

.chat-wrapper {
  position: absolute;
  top: 50%;
  left: 50%;
  transform: translate(-50%, -50%);

  /* Fereastra de chat: mai lată și aproape cât toată înălțimea */
  width: 92%;
  max-width: 40rem;
  height: calc(100% - 2.5rem);
  z-index: 10;

  background: rgba(231, 218, 197, 0.35);
  backdrop-filter: blur(18px);
  -webkit-backdrop-filter: blur(18px);

  border: 1px solid rgba(69, 58, 38, 0.25);
  border-radius: 8px;
  box-shadow: 0 40px 80px -20px rgba(27, 45, 30, 0.35);

  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.chat-header {
  padding: 1rem 2.25rem;
  border-bottom: 1px solid rgba(69, 58, 38, 0.15);
  display: flex;
  justify-content: space-between;
  align-items: center;
  background-color: transparent;
}

.back-link {
  font-family: var(--font-sans);
  font-size: 0.75rem;
  letter-spacing: 0.15em;
  color: var(--chat-brown);
  text-decoration: none;
  border-bottom: 1px solid transparent;
  transition: border-color 0.3s;
}

.back-link:hover {
  border-color: var(--chat-brown);
}

.stylist-info {
  text-align: right;
}

.stylist-title {
  margin: 0;
  font-family: var(--font-serif);
  font-style: italic;
  font-size: 1.5rem;
  color: var(--chat-green);
}

.stylist-status {
  margin: 0;
  font-family: var(--font-sans);
  font-size: 0.75rem;
  letter-spacing: 0.05em;
  color: var(--chat-brown);
  opacity: 0.7;
}

.chat-window {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  padding: 1.6rem 2.25rem;
  display: flex;
  flex-direction: column;
  gap: 1.4rem;
}

.message-row {
  display: flex;
  width: 100%;
}

.row-ai {
  justify-content: flex-start;
}

.row-user {
  justify-content: flex-end;
}

.message-bubble {
  max-width: 78%;
  padding: 1.15rem 1.5rem;
  border-radius: 3px;
  position: relative;
  backdrop-filter: blur(8px);
  -webkit-backdrop-filter: blur(8px);
}

.sender-label {
  display: block;
  font-family: var(--font-sans);
  font-size: 0.65rem;
  letter-spacing: 0.2em;
  margin-bottom: 0.5rem;
  opacity: 0.65;
}

.message-text {
  margin: 0;
  font-size: 0.9rem;
  line-height: 1.6;
  white-space: pre-wrap;
}

.bubble-ai {
  background-color: rgba(27, 45, 30, 0.94);
  color: #f3ead9;
  border-bottom-left-radius: 0;
}

.bubble-ai .message-text {
  font-family: var(--font-serif);
}

.bubble-ai .message-text :deep(b) {
  color: #e5c99b;
  font-weight: 600;
  letter-spacing: 0.01em;
}

.bubble-user {
  background-color: rgba(214, 197, 173, 0.78);
  border: 1px solid rgba(69, 58, 38, 0.28);
  color: #1B2D1E;
  border-bottom-right-radius: 0;
  box-shadow: 0 8px 20px -8px rgba(69, 58, 38, 0.15);
}

.bubble-user .message-text {
  font-family: var(--font-sans);
}

.typing-bubble {
  display: flex;
  align-items: center;
  gap: 0.3rem;
  padding: 1rem 1.5rem;
}

.dot {
  width: 6px;
  height: 6px;
  background-color: #f3ead9;
  border-radius: 50%;
  animation: typing 1.4s infinite ease-in-out both;
}

.dot:nth-child(1) { animation-delay: -0.32s; }
.dot:nth-child(2) { animation-delay: -0.16s; }

@keyframes typing {
  0%, 80%, 100% { transform: scale(0); opacity: 0.4; }
  40% { transform: scale(1); opacity: 1; }
}

.chat-input-area {
  padding: 1rem 2.25rem 1.2rem;
  border-top: 1px solid rgba(69, 58, 38, 0.15);
  background: transparent;
}

.input-box {
  display: flex;
  align-items: center;
  gap: 1rem;
  border-bottom: 1px solid var(--chat-brown);
  padding-bottom: 0.5rem;
}

.mic-pc { color: var(--chat-brown, #5b4632); }

.chat-input {
  flex: 1;
  background: transparent;
  border: none;
  outline: none;
  font-family: var(--font-sans);
  font-size: 1rem;
  color: var(--chat-green);
}

.chat-input::placeholder {
  color: rgba(69, 58, 38, 0.6);
}

.send-btn {
  background: none;
  border: none;
  font-family: var(--font-sans);
  font-weight: 500;
  font-size: 0.8rem;
  letter-spacing: 0.15em;
  color: var(--chat-green);
  cursor: pointer;
  transition: opacity 0.3s;
}

.send-btn:disabled {
  opacity: 0.3;
  cursor: not-allowed;
}

.chat-window::-webkit-scrollbar {
  width: 6px;
}
.chat-window::-webkit-scrollbar-track {
  background: transparent;
}
.chat-window::-webkit-scrollbar-thumb {
  background: rgba(69, 58, 38, 0.2);
  border-radius: 10px;
}

@media (max-width: 1024px) {
  .background-images {
    display: none;
  }
  .chat-wrapper {
    position: relative;
    top: 0;
    left: 0;
    transform: none;
    width: 100%;
    max-width: 100%;
    height: 100%;
    margin: 0;
    background: #e7dac5;
    backdrop-filter: none;
    -webkit-backdrop-filter: none;
    border: none;
    border-radius: 0;
  }
}

/* --- Bara de conversații, note și erori --- */
.session-bar {
  display: flex;
  align-items: center;
  gap: 0.75rem;
  padding: 0.6rem 2.25rem;
  border-bottom: 1px solid rgba(69, 58, 38, 0.15);
}

/* Răspunsurile AI pot fi lungi: le lăsăm mai late decât mesajele tale */
.bubble-ai {
  max-width: 88%;
}

.session-select {
  flex: 1;
  min-width: 0;
  font-family: var(--font-sans);
  font-size: 0.82rem;
  color: var(--chat-green);
  background: transparent;
  border: 1px solid rgba(69, 58, 38, 0.25);
  border-radius: 2px;
  padding: 0.45rem 0.6rem;
}

.session-btn {
  background: none;
  border: none;
  padding: 0.3rem 0;
  font-family: var(--font-sans);
  font-size: 0.7rem;
  letter-spacing: 0.15em;
  color: var(--chat-green);
  cursor: pointer;
}

.session-btn-muted {
  color: var(--chat-brown);
  opacity: 0.7;
}

.session-btn:hover {
  opacity: 1;
  text-decoration: underline;
}

.chat-note {
  margin: auto;
  font-family: var(--font-serif);
  font-style: italic;
  color: var(--chat-brown);
  opacity: 0.8;
}

.chat-error {
  margin: 0 0 0.75rem;
  font-size: 0.85rem;
  color: #6b1f1f;
}

@media (max-width: 600px) {
  .chat-header,
  .session-bar,
  .chat-window,
  .chat-input-area {
    padding-left: 1rem;
    padding-right: 1rem;
  }

  .message-bubble {
    max-width: 92%;
    padding: 0.95rem 1.1rem;
  }
}

/* --- Text formatat (Markdown) în răspunsurile AI --- */
.message-text.md {
  white-space: normal;
}

.message-text.md :deep(p) {
  margin: 0 0 0.7em;
}

.message-text.md :deep(p:last-child),
.message-text.md :deep(ul:last-child),
.message-text.md :deep(ol:last-child) {
  margin-bottom: 0;
}

.message-text.md :deep(h4) {
  margin: 0.9em 0 0.35em;
  font-family: var(--font-sans);
  font-size: 0.72rem;
  font-weight: 500;
  letter-spacing: 0.18em;
  text-transform: uppercase;
  color: #e5c99b;
}

.message-text.md :deep(h4:first-child) {
  margin-top: 0;
}

.message-text.md :deep(ul),
.message-text.md :deep(ol) {
  margin: 0 0 0.7em;
  padding-left: 1.25em;
}

.message-text.md :deep(li) {
  margin: 0.2em 0;
}

.message-text.md :deep(i) {
  opacity: 0.9;
}

.message-text.md :deep(code) {
  font-size: 0.88em;
  padding: 0.05em 0.35em;
  border-radius: 3px;
  background: rgba(243, 234, 217, 0.12);
}

/* Cursorul care clipește cât timp AI-ul scrie */
.message-text.is-streaming::after {
  content: '▍';
  display: inline-block;
  margin-left: 2px;
  color: #e5c99b;
  animation: blink 1s steps(1) infinite;
}

@keyframes blink {
  50% { opacity: 0; }
}

/* --- Poze --- */
.msg-photo {
  display: block;
  max-width: 220px;
  max-height: 260px;
  margin: 0.35rem 0 0.6rem;
  border-radius: 4px;
  object-fit: cover;
}

.photo-chip {
  display: inline-block;
  margin: 0.3rem 0 0.5rem;
  font-size: 0.78rem;
  opacity: 0.75;
}

.attach-preview {
  display: flex;
  align-items: center;
  gap: 0.75rem;
  margin-bottom: 0.75rem;
  font-size: 0.8rem;
  color: var(--chat-brown);
}

.attach-preview img {
  width: 48px;
  height: 48px;
  object-fit: cover;
  border-radius: 4px;
  border: 1px solid rgba(69, 58, 38, 0.25);
}

.attach-remove {
  margin-left: auto;
  background: none;
  border: none;
  font-size: 1.3rem;
  line-height: 1;
  color: var(--chat-brown);
  cursor: pointer;
}

.attach-btn {
  display: flex;
  align-items: center;
  align-self: flex-end;
  padding: 0 0 2px;
  background: none;
  border: none;
  color: var(--chat-brown);
  cursor: pointer;
  opacity: 0.75;
  transition: opacity 0.2s;
}

.attach-btn:hover:not(:disabled) {
  opacity: 1;
}

.attach-btn:disabled {
  opacity: 0.3;
  cursor: not-allowed;
}

/* Câmpul de scris crește singur până la ~6 rânduri */
textarea.chat-input {
  resize: none;
  line-height: 1.5;
  max-height: 160px;
  padding: 0;
}

.input-box .send-btn {
  align-self: flex-end;
}

/* --- Sugestii rapide --- */
.suggestions {
  display: flex;
  flex-wrap: wrap;
  gap: 0.5rem;
  margin-top: 0.25rem;
}

.suggestion {
  padding: 0.5rem 0.9rem;
  font-family: var(--font-sans);
  font-size: 0.8rem;
  color: var(--chat-green);
  background: rgba(255, 250, 240, 0.45);
  border: 1px solid rgba(69, 58, 38, 0.25);
  border-radius: 999px;
  cursor: pointer;
  transition: background-color 0.2s, border-color 0.2s;
}

.suggestion:hover {
  background: rgba(255, 250, 240, 0.75);
  border-color: rgba(69, 58, 38, 0.45);
}
</style>

<!-- Cele două ilustrații se topesc una în alta la mijloc (fără linie vizibilă între ele) -->
<style scoped>
.side-left {
  margin-right: -8%;
  -webkit-mask-image: linear-gradient(to right, #000 72%, transparent 100%);
  mask-image: linear-gradient(to right, #000 72%, transparent 100%);
}

.side-right {
  margin-left: -8%;
  -webkit-mask-image: linear-gradient(to left, #000 72%, transparent 100%);
  mask-image: linear-gradient(to left, #000 72%, transparent 100%);
}
</style>
