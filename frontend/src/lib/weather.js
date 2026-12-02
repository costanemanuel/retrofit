// Vremea, luată direct din browser de la Open-Meteo (gratuit, fără cheie).
// De ce din browser și nu din backend: Open-Meteo limitează cererile pe adresă IP, iar serverele gratuite
// (Render) împart aceeași adresă cu multe alte aplicații → limita se termină repede. Din browser, fiecare
// utilizator folosește propria adresă. Dacă tot nu merge, backend-ul încearcă și el (rezervă).
const FORECAST = 'https://api.open-meteo.com/v1/forecast'
const GEOCODE = 'https://geocoding-api.open-meteo.com/v1/search'

async function getJson(url, ms = 8000) {
  const ctrl = new AbortController()
  const timer = setTimeout(() => ctrl.abort(), ms)
  try {
    const res = await fetch(url, { signal: ctrl.signal })
    if (!res.ok) throw new Error(`Weather service answered ${res.status}`)
    return await res.json()
  } finally {
    clearTimeout(timer)
  }
}

/** Vremea de azi: { tmin, tmax, rain (% șansă de ploaie), code (cod meteo WMO) } sau null dacă nu se poate. */
export async function todayWeather(lat, lon) {
  try {
    const q = new URLSearchParams({
      latitude: lat,
      longitude: lon,
      daily: 'temperature_2m_max,temperature_2m_min,precipitation_probability_max,weather_code',
      timezone: 'auto',
      forecast_days: '1'
    })
    const d = (await getJson(`${FORECAST}?${q}`)).daily
    return {
      tmin: d.temperature_2m_min[0],
      tmax: d.temperature_2m_max[0],
      rain: d.precipitation_probability_max?.[0] ?? 0,
      code: d.weather_code?.[0] ?? 0
    }
  } catch {
    return null
  }
}

/** Numele unui oraș → { name, country, lat, lon } sau null. */
export async function findPlace(name) {
  try {
    const q = new URLSearchParams({ name: name.trim(), count: '1', language: 'en' })
    const r = (await getJson(`${GEOCODE}?${q}`)).results?.[0]
    return r ? { name: r.name, country: r.country || '', lat: r.latitude, lon: r.longitude } : null
  } catch {
    return null
  }
}
