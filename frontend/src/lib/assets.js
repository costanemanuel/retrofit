// The app's own pictures and icons (the same files as the mobile app, copied into src/assets/app).
// import.meta.glob gives us every file's final URL after Vite builds the site.
const photos = import.meta.glob('@/assets/app/photos/*', { eager: true, query: '?url', import: 'default' })
const icons = import.meta.glob('@/assets/app/icons/*.png', { eager: true, query: '?url', import: 'default' })

const byName = (files) =>
  Object.fromEntries(Object.entries(files).map(([path, url]) => [path.split('/').pop().replace(/\.\w+$/, ''), url]))

const PHOTOS = byName(photos)
const ICONS = byName(icons)

/** URL of a photo by file name, e.g. photo('home-hero'). */
export const photo = (name) => PHOTOS[name]

/** URL of an icon by name, e.g. iconUrl('shirt'). */
export const iconUrl = (name) => ICONS[name]
