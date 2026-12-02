// Locul pentru vreme ("Today", "Trip packing"):
//  1. orașul ales de tine (salvat în browser), altfel
//  2. locația browserului (îți cere voie o dată).
// Nu trimitem locația nicăieri în afară de cererea de vreme.
const KEY = 'rf-place'

export function savedPlace() {
  try {
    const p = JSON.parse(localStorage.getItem(KEY))
    return p && typeof p.lat === 'number' && typeof p.lon === 'number' ? p : null
  } catch {
    return null
  }
}

export function savePlace(place) {
  try {
    localStorage.setItem(KEY, JSON.stringify(place))
  } catch {
    /* fără localStorage: ține doar până la refresh */
  }
}

export function currentPosition() {
  return new Promise((resolve, reject) => {
    if (!navigator.geolocation) return reject(new Error('Location is not available.'))
    navigator.geolocation.getCurrentPosition(
      (p) => resolve({ name: 'Your location', lat: p.coords.latitude, lon: p.coords.longitude }),
      reject,
      { timeout: 8000, maximumAge: 30 * 60 * 1000 }
    )
  })
}

/** Orașul salvat sau, dacă nu există, locația browserului (aruncă eroare dacă e refuzată). */
export async function getPlace() {
  return savedPlace() ?? (await currentPosition())
}
