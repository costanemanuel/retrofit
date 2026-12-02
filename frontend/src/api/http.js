// Un singur loc prin care trec toate cererile către backend.
// - adaugă automat token-ul de autentificare
// - transformă erorile într-un mesaj pe care îl putem afișa direct utilizatorului
// - la 401 (token expirat) deloghează userul

export const API_BASE = (import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080').replace(/\/$/, '')

const TOKEN_KEY = 'retrofit.token'
let onUnauthorized = () => {}

export const tokenStorage = {
  get: () => {
    try { return localStorage.getItem(TOKEN_KEY) } catch { return null }
  },
  set: (token) => {
    try { localStorage.setItem(TOKEN_KEY, token) } catch { /* mod privat */ }
  },
  clear: () => {
    try { localStorage.removeItem(TOKEN_KEY) } catch { /* mod privat */ }
  }
}

/** Setat de store-ul de autentificare: ce facem când serverul spune că sesiunea a expirat. */
export const setUnauthorizedHandler = (handler) => { onUnauthorized = handler }

export class ApiError extends Error {
  constructor(message, status) {
    super(message)
    this.status = status
  }
}

export async function request(path, { method = 'GET', body, auth = true } = {}) {
  const headers = {}
  if (body !== undefined) headers['Content-Type'] = 'application/json'
  const token = tokenStorage.get()
  if (auth && token) headers.Authorization = `Bearer ${token}`

  let res
  try {
    res = await fetch(`${API_BASE}${path}`, {
      method,
      headers,
      body: body !== undefined ? JSON.stringify(body) : undefined
    })
  } catch {
    throw new ApiError('Cannot reach the server. Check your connection and try again.', 0)
  }

  if (res.status === 401 && auth && token) {
    onUnauthorized()
    throw new ApiError('Your session has expired. Please log in again.', 401)
  }

  if (res.status === 204) return null

  const text = await res.text()
  let data = null
  if (text) {
    try { data = JSON.parse(text) } catch { data = text }
  }

  if (!res.ok) {
    const message = (data && typeof data === 'object' && data.message) || `Request failed (${res.status}).`
    throw new ApiError(message, res.status)
  }
  return data
}

export const http = {
  get: (path, opts) => request(path, { ...opts, method: 'GET' }),
  post: (path, body, opts) => request(path, { ...opts, method: 'POST', body }),
  put: (path, body, opts) => request(path, { ...opts, method: 'PUT', body }),
  del: (path, opts) => request(path, { ...opts, method: 'DELETE' })
}
