<script setup>
// Rama site-ului pe PC: interfața clasică RetroFit (bara de sus cu linkurile, paginile editoriale).
// Pe telefon se folosește MobileShell.vue (interfața aplicației). Alegerea o face App.vue.
import { computed, ref, watch } from 'vue'
import { RouterLink, RouterView, useRoute } from 'vue-router'
import { ZOOMED_PAGES, displayZoom } from '@/lib/displaySize'
import { auth, isLoggedIn } from '@/stores/auth'

const route = useRoute()
// "Display size" din Account: paginile cu text și formulare se micșorează (CSS zoom), ca la Ctrl + "−" în browser
const pageZoom = computed(() => (ZOOMED_PAGES.includes(route.path) ? { zoom: displayZoom.value } : null))

// Pe telefon: meniul complet se deschide din butonul ☰ și se închide singur la schimbarea paginii
const menuOpen = ref(false)
watch(() => route.fullPath, () => { menuOpen.value = false })

const menuLinks = [
  { to: '/', label: 'Catalog' },
  { to: '/rules', label: 'Rules of Fashion' },
  { to: '/color', label: 'Color Theory' },
  { to: '/tips', label: 'Tips' },
  { to: '/today', label: 'Today' },
  { to: '/wardrobe', label: 'My Wardrobe' },
  { to: '/ai-stylist', label: 'AI Stylist' }
]

// Bara de jos (doar pe telefon): cele mai folosite 5 pagini
const isActive = (path) => (path === '/' ? route.path === '/' : route.path.startsWith(path))

// Se execută fix între dispariția paginii vechi și apariția celei noi (când opacitatea este 0)
const onBeforeEnter = () => {
  const scroller = document.querySelector('.page-content')
  // Fiecare pagină pornește fără „lipirea” de secțiuni (Rules/Color o pornesc singure, doar pe PC)
  if (scroller) scroller.style.scrollSnapType = ''
  if (scroller && !route.hash) {
    scroller.scrollTop = 0
  }
}
</script>

<template>
  <div class="vintage-app">

    <!-- ==========================================
         MENIUL DE NAVIGARE GLOBAL (HEADER)
         ========================================== -->
    <header class="navbar">
      <div class="logo-container">
        <RouterLink to="/" class="logo-title">RetroFit</RouterLink>
        <span class="logo-subtitle">SARTORIAL & VINTAGE</span>
      </div>

      <nav class="nav-links">
        <RouterLink to="/">CATALOG</RouterLink>
        <RouterLink to="/rules">RULES OF FASHION</RouterLink>
        <RouterLink to="/color">COLOR THEORY</RouterLink>
        <RouterLink to="/tips">TIPS</RouterLink>
        <RouterLink to="/today">TODAY</RouterLink>
        <RouterLink to="/wardrobe">MY WARDROBE</RouterLink>
        <RouterLink to="/ai-stylist">AI STYLIST</RouterLink>
        <RouterLink v-if="isLoggedIn" to="/account" class="nav-account" :title="auth.user?.email">
          {{ (auth.user?.username || 'ACCOUNT').toUpperCase() }}
        </RouterLink>
        <RouterLink v-else to="/login" class="nav-account">SIGN IN</RouterLink>
      </nav>

      <!-- Doar pe telefon -->
      <button type="button" class="menu-btn" :aria-expanded="menuOpen" aria-label="Menu" @click="menuOpen = !menuOpen">
        <span :class="['menu-icon', { open: menuOpen }]"><i></i><i></i></span>
      </button>
    </header>

    <!-- Meniul complet pe telefon (panou din sticlă) -->
    <Transition name="sheet">
      <div v-if="menuOpen" class="menu-overlay" @click.self="menuOpen = false">
        <nav class="menu-sheet">
          <span class="menu-eyebrow">SARTORIAL &amp; VINTAGE</span>
          <RouterLink v-for="link in menuLinks" :key="link.to" :to="link.to" class="menu-link">
            {{ link.label }}
          </RouterLink>
          <RouterLink v-if="isLoggedIn" to="/account" class="menu-account">
            {{ auth.user?.username || 'Account' }}
            <small>{{ auth.user?.email }}</small>
          </RouterLink>
          <RouterLink v-else to="/login" class="menu-account">Sign in</RouterLink>
        </nav>
      </div>
    </Transition>

    <!-- ==========================================
         ZONA DINAMICĂ PENTRU CONȚINUT (MAIN)
         Aici se încarcă paginile prin Vue Router
         ========================================== -->
    <main class="page-content">
      <RouterView v-slot="{ Component }">
        <Transition name="page-fade" mode="out-in" @before-enter="onBeforeEnter">
          <component :is="Component" :style="pageZoom" />
        </Transition>
      </RouterView>
    </main>

    <!-- Bara de navigare de jos — doar pe telefon -->
    <nav class="tabbar" aria-label="Main">
      <RouterLink to="/" :class="['tab', { active: isActive('/') }]">
        <svg viewBox="0 0 24 24"><path d="M4 10.5 12 4l8 6.5V20a1 1 0 0 1-1 1h-4.5v-6h-5v6H5a1 1 0 0 1-1-1z"/></svg>
        <span>Home</span>
      </RouterLink>
      <RouterLink to="/rules" :class="['tab', { active: isActive('/rules') || isActive('/color') || isActive('/tips') }]">
        <svg viewBox="0 0 24 24"><path d="M4 5c2.5-1 5.5-1 8 .5 2.5-1.5 5.5-1.5 8-.5v14c-2.5-1-5.5-1-8 .5-2.5-1.5-5.5-1.5-8-.5z"/><path d="M12 5.5v14"/></svg>
        <span>Guide</span>
      </RouterLink>
      <RouterLink to="/wardrobe" :class="['tab', { active: isActive('/wardrobe') }]">
        <svg viewBox="0 0 24 24"><path d="M12 10.5v-.8c0-.8.6-1.2 1.2-1.6.8-.5 1.1-1.3.8-2-.4-.9-1.6-1.2-2.4-.7-.6.3-.9.9-.9 1.5"/><path d="M12 10.5 3 17c-.6.5-.3 1.5.5 1.5h17c.8 0 1.1-1 .5-1.5z"/></svg>
        <span>Wardrobe</span>
      </RouterLink>
      <RouterLink to="/ai-stylist" :class="['tab', { active: isActive('/ai-stylist') }]">
        <svg viewBox="0 0 24 24"><path d="M12 3c.6 4.8 2.2 6.4 7 7-4.8.6-6.4 2.2-7 7-.6-4.8-2.2-6.4-7-7 4.8-.6 6.4-2.2 7-7z"/><path d="M18.5 15.5c.2 1.5.7 2 2 2.2-1.3.2-1.8.7-2 2.2-.2-1.5-.7-2-2-2.2 1.3-.2 1.8-.7 2-2.2z"/></svg>
        <span>Stylist</span>
      </RouterLink>
      <RouterLink :to="isLoggedIn ? '/account' : '/login'" :class="['tab', { active: isActive('/account') || isActive('/login') || isActive('/register') }]">
        <svg viewBox="0 0 24 24"><circle cx="12" cy="8" r="4"/><path d="M4.5 20.5c1-4 4-6 7.5-6s6.5 2 7.5 6"/></svg>
        <span>{{ isLoggedIn ? 'Account' : 'Sign in' }}</span>
      </RouterLink>
    </nav>

  </div>
</template>


<!-- ==========================================================================
     STILURI GLOBALE (Fără 'scoped')
     Se aplică pe tot documentul HTML
     ========================================================================== -->
<style>
/* 1. Importăm fonturile necesare de pe Google Fonts */
@import url('https://fonts.googleapis.com/css2?family=Inter:ital,wght@0,400;0,500;1,400&family=Playfair+Display:ital,wght@0,400;1,500&display=swap');

/* 2. Resetăm marginile și blocăm scroll-ul pe întregul ecran (doar în interfața de PC) */
html.desktop-ui body {
  margin: 0;
  padding: 0;
  /* Blocăm fereastra principală; scroll-ul se face doar în interiorul zonei .page-content */
  overflow: hidden;
}
</style>


<!-- ==========================================================================
     STILURI LOCALE (Cu 'scoped')
     Se aplică strict pe componentele din acest fișier
     ========================================================================== -->
<style scoped>
/* --- 1. VARIABILE ȘI CONTAINERUL PRINCIPAL --- */
.vintage-app {
  /* Unitatea de măsură responsivă pentru proporții perfecte (u = unit) */
  --u: min(1vw, 1.79vh);

  /* Paleta de culori vintage */
  --bg: #E6D9C6;
  --ink: #1B1814;
  --ink-soft: #2A2418;
  --green: #1F3624;
  --btn-green: #253926;
  --brown: #7A6048;
  --line: #AEA693;
  --frame: #453A26;

  /* Fonturile principale */
  --font-serif: 'Playfair Display', Georgia, 'Times New Roman', serif;
  --font-sans: 'Inter', system-ui, -apple-system, 'Segoe UI', Roboto, Arial, sans-serif;

  /* Setări layout aplicație */
  height: 100vh;
  width: 100%;

  background-color: var(--bg);
  display: flex;
  flex-direction: column;
  font-family: var(--font-sans);
  color: var(--ink);
}

/* --- 2. BARA DE NAVIGAȚIE (HEADER) --- */
.navbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  flex-shrink: 0;
  height: calc(var(--u) * 3.8);
  box-sizing: border-box;
  padding: 0 2.8% calc(var(--u) * 0.35) 2.5%;
}

.logo-container {
  display: flex;
  align-items: center;
  gap: calc(var(--u) * 0.9);
}

.logo-title {
  text-decoration: none;
  color: inherit;
  font-family: var(--font-serif);
  font-size: calc(var(--u) * 2.2);
  font-weight: 400;
  line-height: 1;
  margin: 0;
}

.logo-subtitle {
  font-size: calc(var(--u) * 1.05);
  line-height: 1;
  letter-spacing: 0.02em;
  color: var(--ink-soft);
}

.nav-links {
  display: flex;
  gap: calc(var(--u) * 2.05);
}

.nav-links a {
  text-decoration: none;
  color: var(--ink-soft);
  font-size: calc(var(--u) * 1.05);
  letter-spacing: 0.02em;
  transition: color 0.3s;
}

.nav-links a:hover,
.nav-links a.router-link-active {
  color: var(--brown);
}

.nav-links .nav-account {
  padding-left: calc(var(--u) * 2.05);
  border-left: 1px solid var(--line);
  max-width: 14ch;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

/* --- 3. ZONA DE CONȚINUT (MAIN) --- */
.page-content {
  flex: 1;
  overflow-y: scroll;
  overflow-x: hidden;
}

/* --- 4. ANIMAȚII (PAGE FADE) --- */
/* Fade curat, fără transform translateY, ca să nu mai sară pagina în sus la plecare */
.page-fade-enter-active,
.page-fade-leave-active {
  transition: opacity 0.28s ease;
}

.page-fade-enter-from,
.page-fade-leave-to {
  opacity: 0;
}

/* --- 5. ELEMENTE DOAR PENTRU TELEFON (ascunse pe PC) --- */
.menu-btn,
.tabbar {
  display: none;
}

/* ==========================================================================
   TELEFON (ecrane de până la 768px). Pe PC nu se schimbă nimic.
   ========================================================================== */
@media (max-width: 768px) {
  .vintage-app {
    /* Pe PC unitatea vine din lățimea ecranului; pe telefon o mărim ca textul să fie lizibil */
    --u: 2.4vw;
    height: 100dvh;
  }

  /* Bara de sus: logo + buton de meniu, pe sticlă mată */
  .navbar {
    position: relative;
    z-index: 40;
    height: 58px;
    padding: 0 8px 0 18px;
    background: rgba(230, 217, 198, 0.82);
    backdrop-filter: blur(14px);
    -webkit-backdrop-filter: blur(14px);
    border-bottom: 1px solid rgba(69, 58, 38, 0.12);
  }

  .logo-title {
    font-size: 25px;
  }

  .logo-subtitle {
    font-size: 8.5px;
    letter-spacing: 0.2em;
  }

  .nav-links {
    display: none;
  }

  .menu-btn {
    display: flex;
    align-items: center;
    justify-content: center;
    width: 46px;
    height: 46px;
    border: 0;
    background: transparent;
    cursor: pointer;
  }

  .menu-icon {
    position: relative;
    width: 22px;
    height: 12px;
  }

  .menu-icon i {
    position: absolute;
    left: 0;
    right: 0;
    height: 1.6px;
    border-radius: 2px;
    background: var(--ink);
    transition: transform 0.3s ease, top 0.3s ease;
  }

  .menu-icon i:first-child { top: 0; }
  .menu-icon i:last-child { top: 10px; }
  .menu-icon.open i:first-child { top: 5px; transform: rotate(45deg); }
  .menu-icon.open i:last-child { top: 5px; transform: rotate(-45deg); }

  /* Conținutul lasă loc pentru bara de jos */
  .page-content {
    padding-bottom: calc(88px + env(safe-area-inset-bottom));
    -webkit-overflow-scrolling: touch;
  }

  /* Bara de jos: verde închis lucios, iconița activă aurie */
  .tabbar {
    display: flex;
    position: fixed;
    left: 12px;
    right: 12px;
    bottom: calc(10px + env(safe-area-inset-bottom));
    z-index: 50;
    height: 64px;
    padding: 0 4px;
    align-items: center;
    justify-content: space-around;
    border-radius: 24px;
    background: linear-gradient(180deg, rgba(40, 66, 46, 0.97), rgba(19, 33, 24, 0.98));
    box-shadow:
      0 16px 36px rgba(20, 14, 6, 0.35),
      inset 0 1px 0 rgba(255, 255, 255, 0.14);
    backdrop-filter: blur(12px);
    -webkit-backdrop-filter: blur(12px);
  }

  .tab {
    position: relative;
    flex: 1;
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 4px;
    padding: 8px 0;
    color: rgba(244, 238, 228, 0.58);
    text-decoration: none;
    font-size: 10px;
    letter-spacing: 0.06em;
    transition: color 0.25s ease;
  }

  .tab svg {
    width: 23px;
    height: 23px;
    fill: none;
    stroke: currentColor;
    stroke-width: 1.6;
    stroke-linecap: round;
    stroke-linejoin: round;
  }

  .tab.active {
    color: #e5c99b;
  }

  .tab.active::after {
    content: '';
    position: absolute;
    top: 2px;
    width: 4px;
    height: 4px;
    border-radius: 50%;
    background: #e5c99b;
    box-shadow: 0 0 8px rgba(229, 201, 155, 0.9);
  }

  /* Meniul complet */
  .menu-overlay {
    position: fixed;
    inset: 58px 0 0 0;
    z-index: 45;
    background: rgba(27, 24, 20, 0.28);
    backdrop-filter: blur(3px);
    -webkit-backdrop-filter: blur(3px);
  }

  .menu-sheet {
    margin: 10px 12px;
    padding: 22px 24px 18px;
    display: flex;
    flex-direction: column;
    border-radius: 26px;
    background: rgba(244, 238, 228, 0.9);
    border: 1px solid rgba(255, 255, 255, 0.7);
    box-shadow: 0 30px 60px rgba(30, 20, 8, 0.3);
    backdrop-filter: blur(18px);
    -webkit-backdrop-filter: blur(18px);
  }

  .menu-eyebrow {
    font-size: 10px;
    letter-spacing: 0.24em;
    color: var(--brown);
    margin-bottom: 8px;
  }

  .menu-link {
    padding: 11px 0;
    font-family: var(--font-serif);
    font-style: italic;
    font-size: 26px;
    color: var(--green);
    text-decoration: none;
    border-bottom: 1px solid rgba(69, 58, 38, 0.1);
  }

  .menu-link.router-link-exact-active {
    color: var(--brown);
  }

  .menu-account {
    margin-top: 16px;
    display: flex;
    flex-direction: column;
    gap: 2px;
    padding: 14px 18px;
    border-radius: 16px;
    background: linear-gradient(180deg, #2c4a33, #1b2d1e);
    color: #e5c99b;
    text-decoration: none;
    font-size: 15px;
    letter-spacing: 0.04em;
  }

  .menu-account small {
    color: rgba(244, 238, 228, 0.65);
    font-size: 12px;
  }

  .sheet-enter-active,
  .sheet-leave-active {
    transition: opacity 0.25s ease;
  }

  .sheet-enter-active .menu-sheet,
  .sheet-leave-active .menu-sheet {
    transition: transform 0.3s cubic-bezier(0.2, 0.8, 0.2, 1);
  }

  .sheet-enter-from,
  .sheet-leave-to {
    opacity: 0;
  }

  .sheet-enter-from .menu-sheet,
  .sheet-leave-to .menu-sheet {
    transform: translateY(-14px);
  }
}
</style>

<style>
::-webkit-scrollbar {
  width: 14px;
  background-color: #e7dac5;
}

::-webkit-scrollbar-track {
  background-color: #e7dac5;
}

::-webkit-scrollbar-thumb {
  background-color: rgba(69, 58, 38, 0.25);
  border-radius: 10px;
  border: 3px solid #e7dac5;
  background-clip: padding-box;
}

::-webkit-scrollbar-thumb:hover {
  background-color: rgba(69, 58, 38, 0.45);
}

html {
  scrollbar-width: thin;
  scrollbar-color: rgba(69, 58, 38, 0.35) #e7dac5;
}
</style>
