<script setup>
// Privacy — ce date păstrăm și ce facem cu ele. Aceeași pagină pe PC și pe telefon (/privacy).
import { RouterLink } from 'vue-router'

const updated = 'November 2026'

const sections = [
  {
    title: 'What we keep',
    text: 'Your name and email, the pieces in your wardrobe, your outfit journal, the photos of your clothes and your conversations with the stylist. Nothing else.'
  },
  {
    title: 'Your password',
    text: 'Passwords are encrypted with BCrypt — no one can read them, not even us. If you sign in with Google, your password stays with Google and never reaches RetroFit.'
  },
  {
    title: 'The AI stylist',
    text: 'Your questions and the photos you choose to send are processed by Google Gemini to write the answers and recognise your clothes.'
  },
  {
    title: 'What we never do',
    text: 'We do not sell your data, show ads or share your information with anyone.'
  },
  {
    title: 'Your choice',
    text: 'You can delete your account at any time from Account → Delete account. Your wardrobe, journal, photos and conversations are removed permanently.'
  }
]
</script>

<template>
  <div class="privacy">
    <p class="kicker">RetroFit · Privacy</p>
    <h1 class="title">Your wardrobe is yours.</h1>
    <p class="lead">A short, plain account of what we keep and why.</p>

    <section v-for="(s, i) in sections" :key="s.title" class="block">
      <span class="number">{{ String(i + 1).padStart(2, '0') }}</span>
      <div>
        <h2 class="block-title">{{ s.title }}</h2>
        <p class="block-text">{{ s.text }}</p>
      </div>
    </section>

    <p class="footer">
      Questions? Write to <a href="mailto:costanemanuel12@gmail.com">costanemanuel12@gmail.com</a>.<br />
      Last updated {{ updated }} · <RouterLink to="/">Back to RetroFit</RouterLink>
    </p>
  </div>
</template>

<style scoped>
.privacy {
  max-width: 720px;
  margin: 0 auto;
  padding: 48px 24px 140px;
  font-family: 'Inter', system-ui, sans-serif;
  color: #4a4033;
}
.kicker { margin: 0; font-size: 11px; font-weight: 500; letter-spacing: 2.6px; text-transform: uppercase; color: #7a6048; }
.title {
  margin: 10px 0 8px;
  font-family: 'Playfair Display', Georgia, serif;
  font-style: italic;
  font-weight: 600;
  font-size: clamp(34px, 6vw, 52px);
  line-height: 1.15;
  color: #1b2d1e;
}
.lead { margin: 0 0 36px; font-size: 16px; line-height: 1.6; }
.block { display: flex; gap: 20px; padding: 22px 0; border-top: 1px solid rgba(27, 45, 30, 0.12); }
.number { font-family: 'Playfair Display', Georgia, serif; font-style: italic; font-size: 26px; color: #a9823f; min-width: 36px; }
.block-title { margin: 2px 0 6px; font-family: 'Playfair Display', Georgia, serif; font-weight: 600; font-size: 20px; color: #1b2d1e; }
.block-text { margin: 0; font-size: 15px; line-height: 1.65; }
.footer { margin-top: 28px; padding-top: 22px; border-top: 1px solid rgba(27, 45, 30, 0.12); font-size: 13.5px; line-height: 1.7; color: #968a7a; }
.footer a { color: #1b2d1e; font-weight: 600; text-decoration: none; }
</style>
