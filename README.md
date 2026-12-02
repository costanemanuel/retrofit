<div align="center">

<img src="frontend/public/icons/icon-192.png" width="88" alt="RetroFIT logo" />

# RetroFIT

**Your wardrobe, with a stylist inside.**

Photograph the clothes you own. RetroFIT tells you what to wear today, whether a new piece is worth buying, and answers style questions with an AI stylist that knows every item in your closet.

[**Open the app**](https://myretrofit.vercel.app) · [**Download for Android**](../../releases/latest) · [iPhone: install from Safari](#install)

</div>

<p align="center">
  <img src="docs/screenshots/mobile-02-home.jpg" width="200" alt="Home with today's outfit" />
  <img src="docs/screenshots/mobile-07-should-i-buy-it.jpg" width="200" alt="Should I buy it?" />
  <img src="docs/screenshots/mobile-10-ai-stylist.jpg" width="200" alt="AI stylist" />
  <img src="docs/screenshots/mobile-09-recreate-a-look.jpg" width="200" alt="Recreate a look" />
</p>

## Start in 10 seconds

No need to photograph your whole wardrobe before you can try it:

- **Try a sample wardrobe:** one tap adds 26 classic pieces, so every feature works right away. They're marked **SAMPLE** and one tap removes them all, so they never mix with your own clothes.
- **Several pieces, one photo:** lay a few clothes on the bed and take one photo. The AI finds each piece, fills in its details and cuts out its own photo.

## What it does

- **What to wear today:** an outfit from your own clothes, picked for today's weather where you are, the colour rules and what you haven't worn lately. "Another one" gives a different combination, and "I wore this" logs it to your journal.
- **Should I buy it?:** photograph a piece in the shop before you pay. RetroFIT checks it against your wardrobe for duplicates, counts how many new outfits it creates, runs it through the rules of fashion and suggests the best colour for it, plus the real cost per wear. Pieces you're not sure about go to a **wishlist**.
- **Recreate a look:** send a photo of an outfit you like (Pinterest, Instagram, a shop window). Each piece in it is matched to your own wardrobe, and you see exactly what's missing.
- **AI stylist:** a chat that knows your wardrobe and your outfit journal. You can type or send a **voice message in any language**, attach a photo, and have answers read aloud.
- **Your wardrobe:** add pieces by photographing them (one at a time, or several in one photo), and AI fills in the name, category, colours, fabric and fit. You can track prices, mark pieces as in the laundry, keep an outfit journal, see **Insights** (what you really wear, cost per wear, what to let go) and get a capsule audit.
- **The style guide:** the Rules of Fashion, Colour Theory and Tips, written as a short handbook.

<p align="center">
  <img src="docs/screenshots/mobile-06-add-piece.jpg" width="160" alt="Add a piece with AI scan" />
  <img src="docs/screenshots/mobile-05-piece.jpg" width="160" alt="A piece in the wardrobe" />
  <img src="docs/screenshots/mobile-08-wishlist.jpg" width="160" alt="Wishlist" />
  <img src="docs/screenshots/mobile-03-colour-wheel.jpg" width="160" alt="Colour wheel" />
  <img src="docs/screenshots/mobile-04-style-tips.jpg" width="160" alt="Style tips" />
</p>

## Also on desktop

The same account works on a computer, with layouts made for a big screen.

<p align="center">
  <img src="docs/screenshots/desktop-home.jpg" width="49%" alt="Desktop home" />
  <img src="docs/screenshots/desktop-sign-in.jpg" width="49%" alt="Desktop sign in" />
  <img src="docs/screenshots/desktop-should-i-buy-it.jpg" width="49%" alt="Desktop: Should I buy it?" />
  <img src="docs/screenshots/desktop-ai-stylist.jpg" width="49%" alt="Desktop: AI stylist" />
  <img src="docs/screenshots/desktop-today.jpg" width="49%" alt="Desktop: Today" />
  <img src="docs/screenshots/desktop-wardrobe.jpg" width="49%" alt="Desktop: wardrobe" />
</p>

## Install

| Device | How |
|---|---|
| **Android** | Download `RetroFIT.apk` from [Releases](../../releases/latest), open it and tap **Install**. Android may ask you to allow installs from this source. |
| **iPhone / iPad** | Open [myretrofit.vercel.app](https://myretrofit.vercel.app) in **Safari**, tap **Share**, then **Add to Home Screen**. |
| **Computer** | Open [myretrofit.vercel.app](https://myretrofit.vercel.app) in any browser. |

You can sign in with Google or with an email and password.

## How it's built

| Part | Technology |
|---|---|
| Backend | Spring Boot 4 (Java 21), Spring Security with JWT, Spring Data JPA, WebSocket (STOMP) for live chat |
| Database | PostgreSQL on Neon (online), MySQL locally |
| Frontend | Vue 3 + Vite, one codebase with separate phone and desktop layouts |
| Android app | Trusted Web Activity built with PWABuilder: the web app runs full-screen as an installed app |
| AI | Google Gemini for the stylist chat, recognising clothes in photos (adding pieces, several at once with their position in the photo, Should I buy it?, Recreate a look) and voice transcription |
| Other services | Open-Meteo (weather), Google Sign-In, Brevo (password reset emails) |
| Hosting | Render (backend), Vercel (frontend) |

**Not everything is AI.** The *Should I buy it?* verdict and score, the duplicate check, the outfit count, the colour harmony and today's outfit are calculated by the app's own rules engine, so they stay fast, consistent and explainable. Gemini recognises clothes in photos and writes the explanations.

```
retrofit/
├── backend/    Spring Boot API: auth, wardrobe, outfits, buy check, today, insights, AI
├── frontend/   Vue 3 web app (phone + desktop), PWA files for the Android app
└── mobile/     earlier native Expo version (React Native)
```

## Run it locally

You need **Java 21**, **Node 22+** and a **MySQL** server.

**Backend**

```bash
cd backend
cp .env.example .env        # Windows: copy .env.example .env
# fill in DB_PASSWORD, JWT_SECRET and GEMINI_API_KEY in .env
./mvnw spring-boot:run      # Windows: mvnw.cmd spring-boot:run
```

The API runs on `http://localhost:8080`. Tables, roles, categories and the style rules are created on first start.

**Frontend**

```bash
cd frontend
npm install
npm run dev
```

The app runs on `http://localhost:5173`.

### Configuration (`backend/.env`)

| Variable | Purpose |
|---|---|
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | database connection |
| `JWT_SECRET` | signs login tokens (at least 32 characters) |
| `GEMINI_API_KEY` | AI features ([aistudio.google.com/apikey](https://aistudio.google.com/apikey)) |
| `GOOGLE_CLIENT_ID` | Google Sign-In (same as `VITE_GOOGLE_CLIENT_ID` in the frontend) |
| `BREVO_API_KEY` | password reset emails (without it, the reset link is printed in the backend log) |
| `AI_DAILY_LIMIT` | stylist messages per user per day (default 40) |
| `CORS_ALLOWED_ORIGINS` | frontend addresses allowed to call the API |
| `FRONTEND_URL` | used in password reset links |
| `ADMIN_EMAIL` | the account registered with this email becomes ADMIN |

`.env` files are git-ignored, so secrets never go to GitHub.

## Author

**Costan Emanuel Venuț**, Automatică și Informatică Aplicată, Technical University of Cluj-Napoca.
