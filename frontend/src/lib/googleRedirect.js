// Login cu Google pe telefon, prin redirect (fără fereastră pop-up).
// Pe telefon, fereastra pop-up a Google se deschide ca tab nou și de multe ori
// nu mai poate trimite răspunsul înapoi în pagina noastră, așa că butonul rămânea pe „Connecting…”.
// Aici mergem cu toată pagina la Google, iar Google ne aduce înapoi pe /login
// cu token-ul în adresă (#access_token=...). Îl citim, ștergem adresa și facem login cu el.

const STATE_KEY = 'rf-google-state'
let pending = null // rezultatul citit din adresă: { token } sau { error }

// Telefon / tabletă: ecran tactil, fără mouse
export const useRedirect = () =>
  typeof window !== 'undefined' && window.matchMedia?.('(pointer: coarse)').matches

export function startGoogleRedirect(clientId) {
  const state = Math.random().toString(36).slice(2) + Date.now().toString(36)
  try { sessionStorage.setItem(STATE_KEY, state) } catch { /* mod privat */ }
  const params = new URLSearchParams({
    client_id: clientId,
    redirect_uri: `${window.location.origin}/login`,
    response_type: 'token',
    scope: 'openid email profile',
    prompt: 'select_account',
    include_granted_scopes: 'true',
    state
  })
  window.location.assign(`https://accounts.google.com/o/oauth2/v2/auth?${params}`)
}

// Rulează o singură dată, la pornirea aplicației (main.js), înainte de router,
// ca adresa cu token să nu fie schimbată de router înainte s-o citim.
export function captureGoogleRedirect() {
  const hash = window.location.hash
  if (!hash || (!hash.includes('access_token=') && !hash.includes('error='))) return
  const p = new URLSearchParams(hash.slice(1))
  let expected = null
  try { expected = sessionStorage.getItem(STATE_KEY); sessionStorage.removeItem(STATE_KEY) } catch { /* mod privat */ }
  if (!p.get('state') || p.get('state') !== expected) return // nu e răspunsul nostru
  pending = p.get('access_token') ? { token: p.get('access_token') } : { error: p.get('error') || 'failed' }
  // scoatem token-ul din adresă (să nu rămână în istoric)
  window.history.replaceState(window.history.state, '', window.location.pathname + window.location.search)
}

// Butonul Google îl ia o singură dată, când se încarcă pagina de login
export function takeGoogleRedirect() {
  const r = pending
  pending = null
  return r
}
