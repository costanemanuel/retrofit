// Toate endpoint-urile backend-ului, grupate pe zone.
import { http } from './http'

export const authApi = {
  register: (data) => http.post('/api/auth/register', data, { auth: false }),
  login: (data) => http.post('/api/auth/login', data, { auth: false }),
  google: (credential) => http.post('/api/auth/google', { credential }, { auth: false }),
  // Forgot password: 1) cere link pe email  2) schimbă parola cu token-ul din link
  forgotPassword: (email) => http.post('/api/auth/forgot-password', { email }, { auth: false }),
  resetPassword: (token, newPassword) => http.post('/api/auth/reset-password', { token, newPassword }, { auth: false })
}

export const accountApi = {
  me: () => http.get('/api/users/me'),
  update: (data) => http.put('/api/users/me', data),
  changePassword: (data) => http.put('/api/users/me/password', data),
  deleteAccount: (password) => http.post('/api/users/me/delete', { password }),
  // Onboarding: { preferredStyle, usualOccasions: [], completed: true }
  onboarding: (data) => http.put('/api/users/me/onboarding', data)
}

// Ultima listă a garderobei descărcată, ținută în memorie: paginile o arată instant și o reîmprospătează în fundal.
let wardrobeCache = null
export const cachedWardrobe = () => wardrobeCache
const remember = (item) => {
  if (wardrobeCache) wardrobeCache = wardrobeCache.map((i) => (i.id === item.id ? item : i))
  return item
}

export const wardrobeApi = {
  list: async () => (wardrobeCache = await http.get('/api/wardrobe')),
  create: (item) => http.post('/api/wardrobe', item),
  update: async (id, item) => remember(await http.put(`/api/wardrobe/${id}`, item)),
  remove: (id) => http.del(`/api/wardrobe/${id}`),
  // Poza reală a piesei (base64; serverul o micșorează) și scanarea cu AI (nu salvează nimic)
  setPhoto: async (id, photo) => remember(await http.put(`/api/wardrobe/${id}/photo`, photo)),
  removePhoto: async (id) => remember(await http.del(`/api/wardrobe/${id}/photo`)),
  scan: (photo) => http.post('/api/wardrobe/scan', photo),
  // „In the laundry”: piesa la spălat nu apare în Today; clearLaundry = „All clean”
  setLaundry: async (id, inLaundry) => remember(await http.put(`/api/wardrobe/${id}/laundry`, { inLaundry })),
  clearLaundry: () => http.post('/api/wardrobe/laundry/clear', {}),
  // Pornire rapidă: garderoba demo (piese marcate SAMPLE) și mai multe piese dintr-o singură poză
  addSample: () => http.post('/api/wardrobe/sample', {}),
  removeSample: () => http.del('/api/wardrobe/sample'),
  scanMany: (photo) => http.post('/api/wardrobe/scan-many', photo)
}

// "Should I buy it?": poza din magazin → AI recunoaște piesa → backend-ul o compară cu garderoba ta
export const buyCheckApi = {
  check: (photo, price) => http.post('/api/buy-check', { ...photo, price: price || null }),
  analyze: (piece, price) => http.post('/api/buy-check/analyze', { piece, price: price || null }),
  nextBest: () => http.get('/api/buy-check/next-best')
}

// Wishlist: piesele pe care te gândești să le cumperi
export const wishlistApi = {
  list: () => http.get('/api/wishlist'),
  add: (data) => http.post('/api/wishlist', data),
  remove: (id) => http.del(`/api/wishlist/${id}`),
  bought: (id) => http.post(`/api/wishlist/${id}/bought`, {})
}

// "Today": ținuta zilei după vremea din locul tău; place = numele unui oraș → coordonate
export const todayApi = {
  // weather = vremea luată de browser ({ tmin, tmax, rain, code }); fără ea, backend-ul o caută singur
  get: (lat, lon, option = 0, weather = null) =>
    http.get(`/api/today?lat=${lat}&lon=${lon}&option=${option}` +
      (weather ? `&tmin=${weather.tmin}&tmax=${weather.tmax}&rain=${weather.rain}&code=${weather.code}` : '')),
  place: (name) => http.get(`/api/weather/place?name=${encodeURIComponent(name)}`)
}

// „Recreate this look”: poza unei ținute → cum o refaci din garderoba ta
export const looksApi = {
  recreate: (photo) => http.post('/api/looks/recreate', photo)
}

// Insights: ce porți de fapt (din Outfit Journal + prețurile pieselor)
export const insightsApi = {
  get: () => http.get('/api/insights')
}

// Statistici calculate de backend cu interogări custom (JPQL: GROUP BY / NOT EXISTS)
export const statsApi = {
  mostWorn: (limit = 5) => http.get(`/api/wardrobe/stats/most-worn?limit=${limit}`),
  neverWorn: () => http.get('/api/wardrobe/stats/never-worn')
}

export const outfitsApi = {
  list: () => http.get('/api/outfits'),
  create: (outfit) => http.post('/api/outfits', outfit),
  remove: (id) => http.del(`/api/outfits/${id}`)
}

export const aiApi = {
  sessions: () => http.get('/api/ai/sessions'),
  messages: (sessionId) => http.get(`/api/ai/sessions/${sessionId}/messages`),
  deleteSession: (sessionId) => http.del(`/api/ai/sessions/${sessionId}`),
  quota: () => http.get('/api/ai/quota'),
  chat: ({ message, sessionId, image, clientRequestId }) =>
    http.post('/api/ai/chat', { message, sessionId: sessionId ?? null, image: image ?? null, clientRequestId }),
  // mesaj vocal (WAV în base64) → textul, în limba în care ai vorbit
  transcribe: (audio) => http.post('/api/ai/transcribe', { data: audio.data, mimeType: audio.mimeType })
}

export const rulesApi = {
  list: () => http.get('/api/rules', { auth: false })
}
