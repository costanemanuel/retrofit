import { createRouter, createWebHistory } from 'vue-router'
import { defineAsyncComponent, defineComponent, h } from 'vue'
import { auth, isLoggedIn } from '@/stores/auth'
import { isDesktop } from '@/lib/viewport'

// Două interfețe, aceleași adrese:
//   PC      → paginile clasice (src/legacy): Catalog, Rules, Color, Tips, My Wardrobe, AI Stylist, cont
//   telefon → ecranele aplicației mobile (src/views): Home, Guide, Wardrobe, Stylist, Account + piesă / jurnal / audit
// responsive(pc, telefon) alege componenta după lățimea ecranului (lib/viewport.js); fiecare se încarcă doar când e nevoie.
function responsive(desktop, mobile) {
  const Desktop = defineAsyncComponent(desktop)
  const Mobile = defineAsyncComponent(mobile)
  return defineComponent({
    name: 'Responsive',
    inheritAttrs: false,
    setup(_, { attrs }) {
      return () => h(isDesktop.value ? Desktop : Mobile, attrs)
    }
  })
}

const GUIDE_SECTIONS = { rules: '/rules', colors: '/color', tips: '/tips' }

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),

  scrollBehavior(to, from, savedPosition) {
    if (savedPosition) return savedPosition
    if (!to.hash) return { top: 0 }
  },

  routes: [
    { path: '/', name: 'home', component: responsive(() => import('@/legacy/CatalogView.vue'), () => import('@/views/HomeView.vue')) },

    // Ghidul: pe PC trei pagini separate, pe telefon un singur ecran cu tab-uri
    {
      path: '/guide',
      name: 'guide',
      component: () => import('@/views/GuideView.vue'),
      beforeEnter: (to) => (isDesktop.value ? GUIDE_SECTIONS[to.query.section] || '/rules' : true)
    },
    { path: '/rules', component: () => import('@/legacy/RulesView.vue'), beforeEnter: () => (isDesktop.value ? true : { path: '/guide', query: { section: 'rules' } }) },
    { path: '/color', component: () => import('@/legacy/ColorTheoryView.vue'), beforeEnter: () => (isDesktop.value ? true : { path: '/guide', query: { section: 'colors' } }) },
    { path: '/tips', component: () => import('@/legacy/TipsView.vue'), beforeEnter: () => (isDesktop.value ? true : { path: '/guide', query: { section: 'tips' } }) },

    { path: '/wardrobe', name: 'wardrobe', component: responsive(() => import('@/legacy/MyWardrobeView.vue'), () => import('@/views/WardrobeView.vue')), meta: { requiresAuth: true } },
    { path: '/ai-stylist', name: 'ai', component: responsive(() => import('@/legacy/AiStylistView.vue'), () => import('@/views/StylistView.vue')), meta: { requiresAuth: true } },
    { path: '/stylist', name: 'stylist', component: responsive(() => import('@/legacy/AiStylistView.vue'), () => import('@/views/StylistView.vue')), meta: { requiresAuth: true } },
    { path: '/account', name: 'account', component: responsive(() => import('@/legacy/auth/AccountView.vue'), () => import('@/views/AccountView.vue')), meta: { requiresAuth: true } },

    // "Should I buy it?" și Wishlist: aceeași pagină pe PC și pe telefon (pe telefon, cu buton Back)
    { path: '/buy-check', name: 'buy-check', component: () => import('@/views/BuyCheckView.vue'), meta: { requiresAuth: true, stack: true, title: 'Should I buy it?' } },
    { path: '/today', name: 'today', component: () => import('@/views/TodayView.vue'), meta: { requiresAuth: true, stack: true, title: 'Today' } },
    { path: '/recreate', name: 'recreate', component: () => import('@/views/RecreateView.vue'), meta: { requiresAuth: true, stack: true, title: 'Recreate a look' } },
    { path: '/insights', name: 'insights', component: () => import('@/views/InsightsView.vue'), meta: { requiresAuth: true, stack: true, title: 'Insights' } },
    { path: '/wishlist', name: 'wishlist', component: () => import('@/views/WishlistView.vue'), meta: { requiresAuth: true, stack: true, title: 'Wishlist' } },

    // Ecrane doar pentru telefon (pe PC totul se face din pagina My Wardrobe, în ferestre)
    ...[
      { path: '/item/new', name: 'item-new', component: () => import('@/views/ItemNewView.vue'), title: 'New piece' },
      { path: '/item/:id', name: 'item', component: () => import('@/views/ItemEditView.vue'), title: 'Piece' },
      { path: '/journal', name: 'journal', component: () => import('@/views/JournalView.vue'), title: 'Outfit Journal' },
      { path: '/journal/new', name: 'journal-new', component: () => import('@/views/JournalNewView.vue'), title: 'Log outfit' },
      { path: '/audit', name: 'audit', component: () => import('@/views/AuditView.vue'), title: 'Capsule Audit' }
    ].map(({ title, ...r }) => ({
      ...r,
      meta: { requiresAuth: true, stack: true, title },
      beforeEnter: () => (isDesktop.value ? '/wardrobe' : true)
    })),

    { path: '/login', name: 'login', component: responsive(() => import('@/legacy/auth/LoginView.vue'), () => import('@/views/LoginView.vue')), meta: { guestOnly: true, bare: true } },
    { path: '/register', name: 'register', component: responsive(() => import('@/legacy/auth/RegisterView.vue'), () => import('@/views/RegisterView.vue')), meta: { guestOnly: true, bare: true } },

    // Forgot password: cererea link-ului și pagina din email (fără guestOnly: link-ul trebuie să meargă oricum)
    { path: '/forgot-password', name: 'forgot-password', component: responsive(() => import('@/legacy/auth/ForgotPasswordView.vue'), () => import('@/views/ForgotPasswordView.vue')), meta: { bare: true } },
    { path: '/reset-password', name: 'reset-password', component: responsive(() => import('@/legacy/auth/ResetPasswordView.vue'), () => import('@/views/ResetPasswordView.vue')), meta: { bare: true } },

    // Onboarding: ghidul de bun venit, o singură dată, pentru conturile noi (aceeași pagină pe PC și pe telefon)
    { path: '/welcome', name: 'welcome', component: () => import('@/views/OnboardingView.vue'), meta: { requiresAuth: true, bare: true } },
    // „Add pieces”: același ecran ca pasul cu primele piese din ghid (o poză per piesă, sau mai multe piese într-o poză)
    { path: '/add-pieces', name: 'add-pieces', component: () => import('@/views/OnboardingView.vue'), meta: { requiresAuth: true, bare: true } },

    // Confidențialitate: aceeași pagină pe PC și pe telefon
    { path: '/privacy', name: 'privacy', component: () => import('@/views/PrivacyView.vue') },

    { path: '/:pathMatch(.*)*', redirect: '/' }
  ]
})

router.beforeEach((to) => {
  if (to.meta.requiresAuth && !isLoggedIn.value) {
    return { name: 'login', query: { redirect: to.fullPath } }
  }
  if (to.meta.guestOnly && isLoggedIn.value) {
    return { name: 'home' }
  }
  // Cont nou care n-a terminat ghidul → îl ducem la /welcome (o singură dată; după aceea nu mai apare)
  const needsOnboarding = isLoggedIn.value && auth.user?.onboardingCompleted === false
  if (needsOnboarding && !['welcome', 'privacy'].includes(to.name)) {
    return { name: 'welcome' }
  }
  if (to.name === 'welcome' && !needsOnboarding) {
    return { name: 'home' }
  }
})

export default router
