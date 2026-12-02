import { createApp } from 'vue'
import App from './App.vue'
import router from './router'
import { attachRouter, refreshUser } from './stores/auth'
import './assets/styles/app.css'
import { captureGoogleRedirect } from './lib/googleRedirect'

captureGoogleRedirect() // întoarcerea de la Google (login pe telefon), înainte de router

attachRouter(router)
refreshUser()

createApp(App).use(router).mount('#app')

// Aplicația de telefon (TWA / „Install app”) are nevoie de un service worker.
// Al nostru doar arată o pagină „You're offline” fără internet; nu salvează nimic altceva (vezi public/sw.js).
if ('serviceWorker' in navigator && import.meta.env.PROD) {
  window.addEventListener('load', () => navigator.serviceWorker.register('/sw.js').catch(() => {}))
}
