// Pictures that need the login token (the real photos of wardrobe pieces).
// An <img src> cannot send the "Authorization: Bearer ..." header, so we download the photo with fetch
// (which can), turn it into a local blob: URL and give that to the <img>.
// Each photo is downloaded once per page visit; the browser cache keeps it between visits
// (the backend says the photo can be cached, and the ?v= in the URL changes when the photo changes).
import { tokenStorage } from '@/api/http'

const cache = new Map()

export function loadAuthImage(url) {
  if (!url) return Promise.resolve(null)
  if (url.startsWith('blob:') || url.startsWith('data:')) return Promise.resolve(url)
  if (!cache.has(url)) {
    const token = tokenStorage.get()
    const promise = fetch(url, { headers: token ? { Authorization: `Bearer ${token}` } : {} })
      .then((res) => {
        if (!res.ok) throw new Error(`Photo ${res.status}`)
        return res.blob()
      })
      .then((blob) => URL.createObjectURL(blob))
      .catch((err) => {
        cache.delete(url)
        throw err
      })
    cache.set(url, promise)
  }
  return cache.get(url)
}
