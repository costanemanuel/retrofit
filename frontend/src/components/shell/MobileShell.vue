<script setup>
// Rama site-ului pe telefon — la fel ca aplicația mobilă:
//  - bara verde plutitoare jos: Home, Guide, butonul mare cu camera, Wardrobe, Stylist
//    (Account: iconița cu inițialele din colțul Home-ului)
//    (fără cont: Home, Guide, Wardrobe, Stylist, Sign in)
//  - butonul cu camera deschide un meniu cu tot ce pornește de la o poză: scanează o piesă,
//    Should I buy it?, Recreate a look (plus ținuta de azi)
//  - ecranele secundare (piesă, jurnal, audit) au un antet cu buton Back și nu au bara de jos
//  - login / register: fără meniu (meta.bare)
import { computed, ref, watch } from 'vue'
import { RouterLink, RouterView, useRoute, useRouter } from 'vue-router'
import AppIcon from '@/components/app/AppIcon.vue'
import IosInstallHint from '@/components/app/IosInstallHint.vue'
import { isLoggedIn } from '@/stores/auth'
import { dynamicTitle } from '@/lib/pageTitle'

const route = useRoute()
const router = useRouter()

const HOME = { to: '/', label: 'Home', icon: 'home', match: (p) => p === '/' }
const GUIDE = { to: '/guide', label: 'Guide', icon: 'book', match: (p) => p.startsWith('/guide') }
const WARDROBE = { to: '/wardrobe', label: 'Wardrobe', icon: 'hanger', match: (p) => ['/wardrobe', '/item', '/journal', '/audit'].some((x) => p.startsWith(x)) }
const STYLIST = { to: '/stylist', label: 'Stylist', icon: 'sparkle', match: (p) => p.startsWith('/stylist') || p.startsWith('/ai-stylist') }
const CAMERA = { camera: true, to: 'camera', label: 'Camera' }

const tabs = computed(() =>
  isLoggedIn.value
    ? [HOME, GUIDE, CAMERA, WARDROBE, STYLIST]
    : [HOME, GUIDE, WARDROBE, STYLIST, { to: '/login', label: 'Sign in', icon: 'user', match: (p) => p.startsWith('/login') }]
)

// Meniul butonului cu camera
const sheetOpen = ref(false)
const ACTIONS = [
  { to: { path: '/item/new', query: { scan: '1' } }, icon: 'plus', title: 'Add a piece', text: 'Photograph it — AI fills in the details.' },
  { to: '/buy-check', icon: 'bag', title: 'Should I buy it?', text: 'In the shop? Check it against your wardrobe.' },
  { to: '/recreate', icon: 'image', title: 'Recreate a look', text: 'A photo you like, rebuilt from your clothes.' },
  { to: '/today', icon: 'calendar', title: 'What to wear today', text: 'An outfit for today’s weather.' }
]
function go(to) {
  sheetOpen.value = false
  router.push(to)
}
watch(() => route.path, () => { sheetOpen.value = false })

const bare = computed(() => Boolean(route.meta.bare))
const stack = computed(() => Boolean(route.meta.stack))
const pageTitle = computed(() => dynamicTitle.value || route.meta.title || '')
watch(() => route.path, () => { dynamicTitle.value = '' })

function back() {
  if (window.history.state?.back) router.back()
  else router.push(route.path.startsWith('/journal/') ? '/journal' : '/wardrobe')
}
</script>

<template>
  <div :class="['app', 'm-app', { 'is-stack': stack }]">
    <div v-if="stack" class="stack-header">
      <button class="back" type="button" aria-label="Back" @click="back">
        <AppIcon name="chevron-left" :size="22" />
      </button>
      <h1 class="stack-title">{{ pageTitle }}</h1>
    </div>

    <main>
      <RouterView v-slot="{ Component, route: r }">
        <Transition name="m-page" mode="out-in">
          <component :is="Component" :key="r.path" />
        </Transition>
      </RouterView>
    </main>

    <nav v-if="!bare && !stack" class="tabbar" aria-label="Main">
      <template v-for="t in tabs" :key="t.to">
        <button v-if="t.camera" type="button" class="tab cam-tab" aria-label="Camera: add, check or recreate" @click="sheetOpen = true">
          <span class="cam-btn"><AppIcon name="camera" :size="24" /></span>
        </button>
        <RouterLink v-else :to="t.to" :class="['tab', { active: t.match(route.path) }]">
          <AppIcon :name="t.icon" :size="23" />
          <span>{{ t.label }}</span>
        </RouterLink>
      </template>
    </nav>

    <!-- pe iPhone: cum instalezi aplicația (Share → Add to Home Screen) -->
    <IosInstallHint :with-tabbar="!bare && !stack" />

    <Transition name="sheet">
      <div v-if="sheetOpen" class="sheet-backdrop" @click.self="sheetOpen = false">
        <div class="sheet" role="dialog" aria-label="Camera">
          <span class="sheet-grip"></span>
          <p class="sheet-kicker">Start with a photo</p>
          <button v-for="a in ACTIONS" :key="a.title" type="button" class="sheet-row" @click="go(a.to)">
            <span class="sheet-icon"><AppIcon :name="a.icon" :size="21" /></span>
            <span class="sheet-text">
              <span class="sheet-title">{{ a.title }}</span>
              <span class="sheet-sub">{{ a.text }}</span>
            </span>
            <AppIcon name="chevron-right" :size="18" color="var(--muted)" />
          </button>
          <button type="button" class="sheet-close" @click="sheetOpen = false">Close</button>
        </div>
      </div>
    </Transition>
  </div>
</template>

<style>
/* Toate regulile încep cu .m-app, ca să nu atingă interfața de PC */
.m-app.app { min-height: 100vh; min-height: 100dvh; }

.m-app .stack-header {
  position: sticky;
  top: 0;
  z-index: 40;
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 10px calc(var(--page-x) - 8px);
  padding-top: calc(10px + env(safe-area-inset-top));
  background: var(--bg);
}
.m-app .back {
  width: 40px;
  height: 40px;
  border: 0;
  border-radius: 50%;
  background: transparent;
  color: var(--ink);
  display: grid;
  place-items: center;
  cursor: pointer;
}
.m-app .stack-title {
  margin: 0;
  font-family: var(--serif);
  font-style: italic;
  font-weight: 400;
  font-size: 21px;
  color: var(--ink);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.m-app.is-stack .screen { --tabbar-space: 48px; }

.m-app .tabbar {
  position: fixed;
  left: 12px;
  right: 12px;
  bottom: max(env(safe-area-inset-bottom), 10px);
  z-index: 60;
  height: 64px;
  display: flex;
  border-radius: 24px;
  background: linear-gradient(180deg, rgba(40, 66, 46, 0.98), rgba(19, 33, 24, 0.99));
  border-top: 1px solid rgba(255, 255, 255, 0.14);
  box-shadow: 0 10px 28px rgba(20, 14, 6, 0.35);
}
.m-app .tab {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 3px;
  color: rgba(244, 238, 228, 0.58);
  font-weight: 500;
  font-size: 10.5px;
  letter-spacing: 0.4px;
  transition: color 0.15s;
}
.m-app .tab.active { color: var(--gold-light); }
.m-app .cam-tab { border: 0; background: none; padding: 0; cursor: pointer; font: inherit; }
.m-app .cam-btn {
  width: 58px;
  height: 58px;
  margin-top: -26px;
  border-radius: 50%;
  display: grid;
  place-items: center;
  background: linear-gradient(180deg, #f0d9b0, #d9b77e);
  color: #1b2d1e;
  border: 4px solid var(--bg);
  box-shadow: 0 8px 20px rgba(20, 14, 6, 0.35);
  transition: transform 0.15s;
}
.m-app .cam-tab:active .cam-btn { transform: scale(0.94); }

.m-app .sheet-backdrop {
  position: fixed;
  inset: 0;
  z-index: 80;
  display: flex;
  align-items: flex-end;
  background: rgba(19, 33, 24, 0.45);
}
.m-app .sheet {
  width: 100%;
  max-width: 560px;
  margin: 0 auto;
  padding: 10px 16px calc(16px + env(safe-area-inset-bottom));
  border-radius: 26px 26px 0 0;
  background: var(--bg);
  display: flex;
  flex-direction: column;
  gap: 8px;
  box-shadow: 0 -12px 30px rgba(20, 14, 6, 0.25);
}
.m-app .sheet-grip { align-self: center; width: 40px; height: 4px; border-radius: 4px; background: rgba(27, 45, 30, 0.18); margin-bottom: 6px; }
.m-app .sheet-kicker { margin: 4px 4px 4px; font-size: 10.5px; font-weight: 600; letter-spacing: 2.4px; text-transform: uppercase; color: var(--muted); }
.m-app .sheet-row {
  display: flex;
  align-items: center;
  gap: 14px;
  width: 100%;
  padding: 14px;
  border: 1px solid #fff;
  border-radius: 18px;
  background: rgba(251, 248, 243, 0.95);
  box-shadow: 0 4px 14px rgba(58, 46, 28, 0.06);
  text-align: left;
  font: inherit;
  cursor: pointer;
}
.m-app .sheet-row:active { transform: scale(0.99); opacity: 0.9; }
.m-app .sheet-icon { width: 42px; height: 42px; flex-shrink: 0; border-radius: 14px; display: grid; place-items: center; background: linear-gradient(135deg, #2e4b35, #1b2d1e); color: var(--gold-light); }
.m-app .sheet-text { flex: 1; min-width: 0; display: flex; flex-direction: column; gap: 2px; }
.m-app .sheet-title { font-family: var(--serif); font-weight: 600; font-size: 16.5px; color: var(--ink); }
.m-app .sheet-sub { font-size: 12.5px; line-height: 1.4; color: var(--muted); }
.m-app .sheet-close { margin-top: 4px; height: 48px; border: 0; border-radius: 16px; background: transparent; font: inherit; font-weight: 600; font-size: 13px; letter-spacing: 1.4px; text-transform: uppercase; color: var(--ink); cursor: pointer; }
.sheet-enter-active, .sheet-leave-active { transition: opacity 0.2s ease; }
.sheet-enter-active .sheet, .sheet-leave-active .sheet { transition: transform 0.24s ease; }
.sheet-enter-from, .sheet-leave-to { opacity: 0; }
.sheet-enter-from .sheet, .sheet-leave-to .sheet { transform: translateY(100%); }

.m-page-enter-active, .m-page-leave-active { transition: opacity 0.18s ease, transform 0.18s ease; }
.m-page-enter-from { opacity: 0; transform: translateY(8px); }
.m-page-leave-to { opacity: 0; }
</style>
