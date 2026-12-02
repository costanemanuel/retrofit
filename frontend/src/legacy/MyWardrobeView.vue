<script setup>
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { useRouter } from 'vue-router'

import { wardrobeApi, outfitsApi } from '@/api'
import WardrobeAuditModal from '@/components/wardrobe/WardrobeAuditModal.vue'
import OutfitJournalModal from '@/components/wardrobe/OutfitJournalModal.vue'
// Nou: aceeași "poză" a piesei ca în aplicația mobilă (iconiță colorată sau poza reală) + scanare cu AI
import GarmentTile from '@/components/app/GarmentTile.vue'
import { formatSeasons, garmentIcon, parsePrice } from '@/lib/wardrobe'
import { choosePhoto, photoUrl } from '@/lib/photo'

const outfitLogs = ref([])
const showJournal = ref(false)
const savingOutfit = ref(false)
const selectedForOutfitIds = ref([])

const fetchOutfits = async () => {
  try {
    outfitLogs.value = await outfitsApi.list()
  } catch (err) {
    console.error('Could not load outfit journal:', err)
  }
}

// Calculează de câte ori a fost purtată fiecare piesă
const wearCounts = computed(() => {
  const map = {}
  for (const log of outfitLogs.value) {
    for (const piece of (log.items || [])) {
      map[piece.id] = (map[piece.id] || 0) + 1
    }
  }
  return map
})

const selectedOutfitItems = computed(() =>
  wardrobeItems.value.filter(i => selectedForOutfitIds.value.includes(i.id))
)

// „In the laundry”: piesa la spălat nu e propusă de Today până o marchezi curată
const toggleLaundry = async (item) => {
  try {
    const saved = await wardrobeApi.setLaundry(item.id, !item.inLaundry)
    const i = wardrobeItems.value.findIndex((x) => x.id === item.id)
    if (i !== -1) wardrobeItems.value[i] = saved
  } catch (e) {
    window.alert(e.message || 'Could not update the piece.')
  }
}

const toggleSelectForOutfit = (id) => {
  if (selectedForOutfitIds.value.includes(id)) {
    selectedForOutfitIds.value = selectedForOutfitIds.value.filter(x => x !== id)
  } else {
    selectedForOutfitIds.value.push(id)
  }
}

const handleSaveOutfit = async (payload) => {
  savingOutfit.value = true
  try {
    await outfitsApi.create(payload)
    selectedForOutfitIds.value = []
    await fetchOutfits()
    triggerToast(`Logged outfit "${payload.title}"`)
  } catch (err) {
    console.error('Could not log outfit:', err)
    triggerToast(err.message)
  } finally {
    savingOutfit.value = false
  }
}

const handleDeleteOutfit = async (logId) => {
  try {
    await outfitsApi.remove(logId)
    outfitLogs.value = outfitLogs.value.filter(o => o.id !== logId)
    triggerToast('Removed outfit entry')
  } catch (err) {
    console.error('Could not delete outfit:', err)
    triggerToast(err.message)
  }
}

const showAudit = ref(false)

const handleAddSuggestedCategory = (categoryName) => {
  showAudit.value = false
  selectedCategory.value = categoryName
  openCreateForm()
}

const router = useRouter()

const normalized = (value) => (value ?? '').toString().trim().toLowerCase()

// ---------------------------------------------------------------------------
// STARE
// ---------------------------------------------------------------------------
const wardrobeItems = ref([])
const loading = ref(true)
const loadError = ref('')

// Filtre interactive
const selectedCategory = ref('ALL')
const selectedSeasonFilter = ref('ALL')
const selectedColorFilter = ref('ALL')
const searchQuery = ref('')
const sortBy = ref('newest')
const searchInputRef = ref(null)

// Formular & Modal
const showForm = ref(false)
const isEditing = ref(false)
const editingId = ref(null)
const saving = ref(false)
const formError = ref('')
const formSnapshot = ref('')

// Ștergere & Feedback Toast
const pendingDeleteId = ref(null)
const deleteError = ref('')
const toastMessage = ref('')
let toastTimeout = null

// Culorile piesei curente (1 până la 3)
const selectedColors = ref([{ name: 'Cream', hex: '#F3EAD9' }])
const activeColorIndex = ref(0)

// ---------------------------------------------------------------------------
// DATE DE REFERINȚĂ
// ---------------------------------------------------------------------------
const categoryCards = [
  { id: 'ALL', name: 'All pieces' },
  { id: 'Tops', name: 'Tops' },
  { id: 'Tailoring', name: 'Tailoring' },
  { id: 'Outerwear', name: 'Outerwear' },
  { id: 'Bottoms', name: 'Bottoms' },
  { id: 'Activewear', name: 'Activewear & Lounge' },
  { id: 'Footwear', name: 'Footwear' },
  { id: 'Accessories', name: 'Accessories' },
  { id: 'One-pieces', name: 'One-pieces' }
]

const selectableCategories = categoryCards.filter(c => c.id !== 'ALL').map(c => c.id)

const sartorialPalette = [
  { name: 'Cream', hex: '#F3EAD9' },
  { name: 'Ivory White', hex: '#FAFAFA' },
  { name: 'Sand Beige', hex: '#D8C8B0' },
  { name: 'Camel', hex: '#C19A6B' },
  { name: 'Taupe', hex: '#8B7D6B' },
  { name: 'Espresso Brown', hex: '#3B281E' },
  { name: 'Chocolate Brown', hex: '#5C3A21' },
  { name: 'Olive', hex: '#4A5D23' },
  { name: 'Sage Green', hex: '#7A8B74' },
  { name: 'Forest Green', hex: '#1B2D1E' },
  { name: 'Navy', hex: '#1B2A4A' },
  { name: 'Slate Blue', hex: '#536878' },
  { name: 'Light Blue', hex: '#AFC4D6' },
  { name: 'Charcoal', hex: '#36454F' },
  { name: 'Heather Grey', hex: '#9AA0A6' },
  { name: 'Burgundy', hex: '#631D28' },
  { name: 'Terracotta', hex: '#A44A3F' },
  { name: 'Mustard Ochre', hex: '#C49133' },
  { name: 'Black', hex: '#1A1A1A' }
]

const fabrics = [
  'Wool', 'Cashmere', 'Merino Wool', 'Cotton', 'Cotton-Elastane Blend',
  'Heavyweight Cotton / Fleece', 'French Terry', 'Polyester / Dry-Fit',
  'Performance / Technical Knit', 'Linen', 'Tweed', 'Flannel', 'Denim',
  'Corduroy', 'Leather', 'Suede', 'Silk', 'Stainless Steel / Metal', 'Canvas'
]

const patterns = [
  { id: 'Solid', name: 'Solid', hint: 'Plain, no pattern', cssClass: 'pat-solid' },
  { id: 'Pinstripe', name: 'Pinstripe', hint: 'Fine vertical stripes', cssClass: 'pat-pinstripe' },
  { id: 'Striped', name: 'Striped', hint: 'Classic stripes', cssClass: 'pat-striped' },
  { id: 'Checked', name: 'Checked', hint: 'Checks / tartan', cssClass: 'pat-checked' },
  { id: 'Herringbone', name: 'Herringbone', hint: 'Zig-zag weave', cssClass: 'pat-herringbone' },
  { id: 'Houndstooth', name: 'Houndstooth', hint: 'Dogtooth check', cssClass: 'pat-houndstooth' },
  { id: 'Floral', name: 'Floral', hint: 'Botanical print', cssClass: 'pat-floral' }
]

const garmentFits = [
  'Slim Fit', 'Regular Fit', 'Relaxed Fit', 'Loose Fit', 'Oversized Fit',
  'Boxy Fit', 'Straight Fit', 'Wide Leg Fit', 'Barrel Fit', 'Balloon Fit',
  'Skinny Fit', 'Tapered Fit'
]

const footwearStyles = [
  'Penny Loafers', 'Tassel Loafers', 'Horsebit Loafers', 'Oxford / Dress Shoes',
  'Derby / Brogues', 'Chelsea Boots', 'Chukka / Desert Boots',
  'Minimalist Leather Sneakers', 'Retro / Athletic Sneakers', 'Running / Gym Trainers'
]

const accessoryTypes = [
  'Dress Watch (Strap)', 'Classic Watch (Bracelet)', 'Sport / Smartwatch',
  'Classic Belt', 'Braided / Casual Belt', 'Gloves', 'Driving Gloves',
  'Necktie / Bowtie', 'Pocket Square', 'Scarf / Winter Muffler',
  'Classic Sunglasses', 'Briefcase / Weekender Bag', 'Cardholder / Wallet',
  'Hat / Flat Cap'
]

const seasons = ['Spring', 'Summer', 'Autumn', 'Winter']

// ---------------------------------------------------------------------------
// TOAST NOTIFICATION
// ---------------------------------------------------------------------------
const triggerToast = (msg) => {
  toastMessage.value = msg
  if (toastTimeout) clearTimeout(toastTimeout)
  toastTimeout = setTimeout(() => {
    toastMessage.value = ''
  }, 3200)
}

// ---------------------------------------------------------------------------
// ACCESORI PENTRU DATE SALVATE
// ---------------------------------------------------------------------------
const itemName = (item) => item.customName || item.effectiveName || ''
const itemCategory = (item) => item.category || item.effectiveCategory || ''
const itemColor = (item) => item.color || item.effectiveColor || ''
const itemFabric = (item) => item.fabric || item.effectiveFabric || 'Wool'
const itemPattern = (item) => item.pattern || item.effectivePattern || 'Solid'
const itemFit = (item) => item.fit || 'Regular Fit'
const itemSeason = (item) => item.season || 'All-Season'

// Iconița piesei (cămașă, pantof, ceas…) aleasă după categorie, tip și nume — ca în aplicație
const tileIcon = (item) => garmentIcon(itemCategory(item), item.fit, itemName(item))

const withCurrent = (options, current) =>
  current && !options.includes(current) ? [current, ...options] : options

// ---------------------------------------------------------------------------
// FORMULAR
// ---------------------------------------------------------------------------
const emptyForm = () => ({
  customName: '',
  category: 'Bottoms',
  color: 'Cream (#F3EAD9)',
  fabric: 'Wool',
  pattern: 'Solid',
  fit: 'Relaxed Fit',
  season: 'All-Season',
  notes: '',
  price: ''
})

const form = ref(emptyForm())

const categoryOptions = computed(() => withCurrent(selectableCategories, form.value.category))

const baseFitOptions = computed(() => {
  if (form.value.category === 'Footwear') return footwearStyles
  if (form.value.category === 'Accessories') return accessoryTypes
  return garmentFits
})
const fitOptions = computed(() => withCurrent(baseFitOptions.value, form.value.fit))
const fabricOptions = computed(() => withCurrent(fabrics, form.value.fabric))
const patternOptions = computed(() => {
  if (patterns.some(p => p.id === form.value.pattern)) return patterns
  return [
    ...patterns,
    { id: form.value.pattern, name: form.value.pattern, hint: 'Saved pattern', cssClass: 'pat-solid' }
  ]
})

const fitFieldLabel = computed(() => {
  if (form.value.category === 'Footwear') return 'Shoe style'
  if (form.value.category === 'Accessories') return 'Accessory type'
  return 'Cut / fit'
})

const getCardFitLabel = (categoryName) => {
  const cat = normalized(categoryName)
  if (cat === 'footwear') return 'SHOE STYLE'
  if (cat === 'accessories') return 'ACCESSORY TYPE'
  return 'CUT / FIT'
}

const onCategoryChange = () => {
  const cat = form.value.category
  const options = cat === 'Footwear' ? footwearStyles
    : cat === 'Accessories' ? accessoryTypes
    : garmentFits

  if (!options.includes(form.value.fit)) {
    form.value.fit = options[0]
  }
  if (cat === 'Footwear' && !['Leather', 'Suede', 'Canvas'].includes(form.value.fabric)) {
    form.value.fabric = 'Leather'
  } else if (cat === 'Activewear' && form.value.fabric === 'Wool') {
    form.value.fabric = 'Heavyweight Cotton / Fleece'
  }
}

// ---------------------------------------------------------------------------
// CULORI
// ---------------------------------------------------------------------------
const activeHex = computed(() => selectedColors.value[activeColorIndex.value]?.hex || '#F3EAD9')
const colorSummary = computed(() => selectedColors.value.map(c => c.name).join(' + '))
const slotLabel = computed(() =>
  ['main color', 'second color', 'third color'][activeColorIndex.value] || 'color'
)

const syncFormColorString = () => {
  form.value.color = selectedColors.value.map(c => `${c.name} (${c.hex})`).join(' + ')
}

const addColorSlot = () => {
  if (selectedColors.value.length >= 3) return
  const defaultNext = selectedColors.value.length === 1
    ? { name: 'Navy', hex: '#1B2A4A' }
    : { name: 'Camel', hex: '#C19A6B' }
  selectedColors.value.push(defaultNext)
  activeColorIndex.value = selectedColors.value.length - 1
  syncFormColorString()
}

const removeColorSlot = (idx) => {
  if (selectedColors.value.length <= 1) return
  selectedColors.value.splice(idx, 1)
  if (activeColorIndex.value >= selectedColors.value.length) {
    activeColorIndex.value = selectedColors.value.length - 1
  }
  syncFormColorString()
}

const hexToRgb = (hex) => {
  const num = parseInt(hex.replace('#', ''), 16)
  return { r: (num >> 16) & 255, g: (num >> 8) & 255, b: num & 255 }
}

const getNearestColorName = (hex) => {
  const target = hexToRgb(hex)
  let minDistance = Infinity
  let closestName = 'Custom Shade'
  for (const item of sartorialPalette) {
    const rgb = hexToRgb(item.hex)
    const dist = Math.hypot(target.r - rgb.r, target.g - rgb.g, target.b - rgb.b)
    if (dist < minDistance) {
      minDistance = dist
      closestName = item.name
    }
  }
  return closestName
}

const onColorWheelChange = (event) => {
  const hex = event.target.value.toUpperCase()
  selectedColors.value[activeColorIndex.value] = { name: getNearestColorName(hex), hex }
  syncFormColorString()
}

const selectPresetColor = (colorObj) => {
  selectedColors.value[activeColorIndex.value] = { name: colorObj.name, hex: colorObj.hex.toUpperCase() }
  syncFormColorString()
}

const isPresetActive = (hex) => activeHex.value.toUpperCase() === hex.toUpperCase()

const parseSavedColors = (colorStr) => {
  if (!colorStr || !colorStr.trim()) {
    return [{ name: 'Cream', hex: '#F3EAD9' }]
  }
  return colorStr.split('+').map(p => p.trim()).filter(Boolean).map(part => {
    const hexMatch = part.match(/#[0-9A-Fa-f]{6}/)
    const cleanName = part.replace(/\s*\(#[0-9A-Fa-f]{6}\)/, '').trim()
    if (hexMatch) {
      return { name: cleanName || getNearestColorName(hexMatch[0]), hex: hexMatch[0].toUpperCase() }
    }
    const found = sartorialPalette.find(c => part.toLowerCase().includes(c.name.toLowerCase()))
    return found ? { name: found.name, hex: found.hex } : { name: part, hex: '#8B7D6B' }
  })
}

const formatColorNamesOnly = (colorStr) =>
  parseSavedColors(colorStr).map(c => c.name).join(' + ')

// Culorile prezente efectiv în garderoba utilizatorului (pentru filtrul rapid)
const activeWardrobeColors = computed(() => {
  const map = new Map()
  for (const item of wardrobeItems.value) {
    const cols = parseSavedColors(itemColor(item))
    for (const c of cols) {
      if (!map.has(c.name)) {
        map.set(c.name, { name: c.name, hex: c.hex, count: 1 })
      } else {
        map.get(c.name).count++
      }
    }
  }
  return Array.from(map.values()).sort((a, b) => b.count - a.count)
})

// ---------------------------------------------------------------------------
// SEZOANE
// ---------------------------------------------------------------------------
const seasonList = (value) => {
  if (value === 'All-Season') return [...seasons]
  return (value || '').split(',').map(s => s.trim()).filter(Boolean)
}

const isSeasonSelected = (s) => seasonList(form.value.season).includes(s)
const isAllSeason = computed(() => seasons.every(s => isSeasonSelected(s)))

const toggleSeason = (s) => {
  let current = seasonList(form.value.season)
  if (current.includes(s)) {
    if (current.length > 1) current = current.filter(x => x !== s)
  } else {
    current = [...current, s]
  }
  form.value.season = current.length === seasons.length
    ? 'All-Season'
    : seasons.filter(x => current.includes(x)).join(', ')
}

const selectAllSeasons = () => {
  form.value.season = 'All-Season'
}

// ---------------------------------------------------------------------------
// DATE: ÎNCĂRCARE, FILTRARE, SORTARE
// ---------------------------------------------------------------------------
const fetchWardrobe = async ({ silent = false } = {}) => {
  if (!silent) loading.value = true
  loadError.value = ''
  try {
    wardrobeItems.value = await wardrobeApi.list()
  } catch (err) {
    console.error('Could not load wardrobe:', err)
    loadError.value = err.status === 0
      ? 'We could not reach the server. Check that the backend is running.'
      : err.message
  } finally {
    loading.value = false
  }
}

// --- Garderoba demo (piese marcate SAMPLE) ---
const sampleCount = computed(() => wardrobeItems.value.filter((i) => i.sample).length)
const sampleBusy = ref(false)
const addSample = async () => {
  sampleBusy.value = true
  try {
    const res = await wardrobeApi.addSample()
    await fetchWardrobe({ silent: true })
    triggerToast(`Sample wardrobe added: ${res.added} pieces.`)
  } catch (err) {
    deleteError.value = err.message || 'Could not add the sample wardrobe.'
  } finally {
    sampleBusy.value = false
  }
}
const removeSamples = async () => {
  if (!window.confirm(`Remove the ${sampleCount.value} pieces marked SAMPLE? Your own pieces stay.`)) return
  sampleBusy.value = true
  try {
    const res = await wardrobeApi.removeSample()
    await fetchWardrobe({ silent: true })
    triggerToast(`${res.removed} sample pieces removed.`)
  } catch (err) {
    deleteError.value = err.message || 'Could not remove the sample pieces.'
  } finally {
    sampleBusy.value = false
  }
}

const categoryCounts = computed(() => {
  const counts = { ALL: wardrobeItems.value.length }
  for (const cat of selectableCategories) counts[cat] = 0
  for (const item of wardrobeItems.value) {
    const key = selectableCategories.find(c => normalized(c) === normalized(itemCategory(item)))
    if (key) counts[key]++
  }
  return counts
})

const visibleItems = computed(() => {
  const q = normalized(searchQuery.value)
  let list = wardrobeItems.value

  // 1. Filtru Categorie
  if (selectedCategory.value !== 'ALL') {
    list = list.filter(item => normalized(itemCategory(item)) === normalized(selectedCategory.value))
  }

  // 2. Filtru Sezon
  if (selectedSeasonFilter.value !== 'ALL') {
    list = list.filter(item => {
      const s = itemSeason(item)
      if (selectedSeasonFilter.value === 'All-Season') return s === 'All-Season'
      return s === 'All-Season' || seasonList(s).includes(selectedSeasonFilter.value)
    })
  }

  // 3. Filtru Culoare
  if (selectedColorFilter.value !== 'ALL') {
    list = list.filter(item =>
      parseSavedColors(itemColor(item)).some(
        c => normalized(c.name) === normalized(selectedColorFilter.value)
      )
    )
  }

  // 4. Filtru Căutare text
  if (q) {
    list = list.filter(item =>
      [
        itemName(item), itemCategory(item), itemColor(item), itemFabric(item),
        itemPattern(item), itemFit(item), itemSeason(item), item.notes || ''
      ].some(value => normalized(value).includes(q))
    )
  }

  // 5. Sortare
  const sorted = [...list]
  if (sortBy.value === 'name') {
    sorted.sort((a, b) => itemName(a).localeCompare(itemName(b)))
  } else if (sortBy.value === 'newest') {
    sorted.sort((a, b) => (b.id || 0) - (a.id || 0))
  }
  return sorted
})

const hasActiveFilters = computed(() =>
  selectedCategory.value !== 'ALL' ||
  selectedSeasonFilter.value !== 'ALL' ||
  selectedColorFilter.value !== 'ALL' ||
  normalized(searchQuery.value) !== ''
)

const clearFilters = () => {
  selectedCategory.value = 'ALL'
  selectedSeasonFilter.value = 'ALL'
  selectedColorFilter.value = 'ALL'
  searchQuery.value = ''
}

const toggleColorFilter = (colorName) => {
  selectedColorFilter.value = selectedColorFilter.value === colorName ? 'ALL' : colorName
}

const askStylistAboutItem = (item) => {
  router.push({
    path: '/ai-stylist',
    query: { garment: itemName(item) }
  })
}

// ---------------------------------------------------------------------------
// POZA REALĂ ȘI SCANAREA CU AI (în formular)
//  - poza aleasă stă în browser (pendingPhoto) până apeși Save; atunci PUT /api/wardrobe/{id}/photo
//  - "Scan with AI": poza merge la POST /api/wardrobe/scan, Gemini recunoaște piesa și completăm formularul
// ---------------------------------------------------------------------------
const pendingPhoto = ref(null)        // { uri, mimeType, data } — poza nouă, încă neurcată
const removePhotoOnSave = ref(false)  // utilizatorul a apăsat Remove pe o poză existentă
const scanning = ref(false)
const scanNote = ref('')

const editingItem = computed(() => wardrobeItems.value.find(i => i.id === editingId.value) || null)
const formPhoto = computed(() => {
  if (pendingPhoto.value) return pendingPhoto.value.uri
  if (removePhotoOnSave.value || !isEditing.value || !editingItem.value) return null
  return photoUrl(editingItem.value)
})

const resetPhotoState = () => {
  pendingPhoto.value = null
  removePhotoOnSave.value = false
  scanning.value = false
  scanNote.value = ''
}

const pickFormPhoto = async () => {
  const picked = await choosePhoto()
  if (!picked) return
  pendingPhoto.value = picked
  removePhotoOnSave.value = false
}

const clearFormPhoto = () => {
  pendingPhoto.value = null
  removePhotoOnSave.value = true
}

/** Pune în formular ce a recunoscut AI-ul (valorile vin deja validate de backend). */
const applyScan = (scan) => {
  form.value = {
    ...form.value,
    customName: scan.name,
    category: scan.category,
    fabric: scan.fabric,
    pattern: scan.pattern,
    fit: scan.fit,
    season: formatSeasons(scan.seasons),
    notes: scan.notes || form.value.notes
  }
  const colors = scan.colors.map(n => sartorialPalette.find(p => p.name === n)).filter(Boolean)
  selectedColors.value = (colors.length ? colors : [sartorialPalette[0]]).map(c => ({ name: c.name, hex: c.hex.toUpperCase() }))
  activeColorIndex.value = 0
  syncFormColorString()
}

const runScan = async (picked) => {
  pendingPhoto.value = picked
  removePhotoOnSave.value = false
  scanning.value = true
  scanNote.value = ''
  formError.value = ''
  try {
    applyScan(await wardrobeApi.scan({ mimeType: picked.mimeType, data: picked.data }))
    scanNote.value = 'Filled in by AI — check the details, then save.'
  } catch (err) {
    formError.value = `${err.message || 'The AI could not recognise the piece.'} You can still fill it in by hand — the photo stays attached.`
  } finally {
    scanning.value = false
  }
}

const scanInForm = async () => {
  const picked = await choosePhoto()
  if (picked) await runScan(picked)
}

// Butonul din antet: deschide formularul și imediat fereastra de alegere a pozei
const startScanFromHero = async () => {
  openCreateForm()
  const picked = await choosePhoto()
  if (picked) await runScan(picked)
  else closeForm({ force: true })
}

// ---------------------------------------------------------------------------
// DESCHIDERE / ÎNCHIDERE FORMULAR (CREATE, EDIT, DUPLICATE)
// ---------------------------------------------------------------------------
const snapshotOf = () => JSON.stringify({ ...form.value, colors: selectedColors.value })
const isDirty = computed(() =>
  showForm.value && (snapshotOf() !== formSnapshot.value || Boolean(pendingPhoto.value) || removePhotoOnSave.value)
)

const openCreateForm = () => {
  isEditing.value = false
  editingId.value = null
  selectedColors.value = [{ name: 'Cream', hex: '#F3EAD9' }]
  activeColorIndex.value = 0

  const initialCategory = selectedCategory.value !== 'ALL' ? selectedCategory.value : 'Bottoms'
  const next = emptyForm()
  next.category = initialCategory

  if (initialCategory === 'Footwear') {
    next.fit = footwearStyles[0]
    next.fabric = 'Leather'
  } else if (initialCategory === 'Accessories') {
    next.fit = accessoryTypes[0]
    next.fabric = 'Leather'
  } else if (initialCategory === 'Activewear') {
    next.fabric = 'Heavyweight Cotton / Fleece'
  }

  form.value = next
  syncFormColorString()
  formError.value = ''
  resetPhotoState()
  formSnapshot.value = snapshotOf()
  showForm.value = true
}

const populateFormFromItem = (item, { duplicate = false } = {}) => {
  isEditing.value = !duplicate
  editingId.value = duplicate ? null : item.id
  pendingDeleteId.value = null

  const savedColor = itemColor(item) || 'Cream (#F3EAD9)'
  selectedColors.value = parseSavedColors(savedColor)
  activeColorIndex.value = 0

  const cat = itemCategory(item) || 'Bottoms'
  form.value = {
    customName: duplicate ? `${itemName(item)} (Copy)` : itemName(item),
    category: cat,
    color: savedColor,
    fabric: itemFabric(item),
    pattern: itemPattern(item),
    fit: item.fit || (cat === 'Footwear' ? footwearStyles[0]
      : cat === 'Accessories' ? accessoryTypes[0]
      : 'Regular Fit'),
    season: item.season || 'All-Season',
    notes: item.notes || '',
    price: item.price ?? ''
  }
  syncFormColorString()
  formError.value = ''
  resetPhotoState()
  formSnapshot.value = snapshotOf()
  showForm.value = true
}

const openEditForm = (item) => populateFormFromItem(item, { duplicate: false })
const openDuplicateForm = (item) => populateFormFromItem(item, { duplicate: true })

const closeForm = ({ force = false } = {}) => {
  if (!force && isDirty.value) {
    const discard = window.confirm('You have unsaved changes. Close without saving?')
    if (!discard) return
  }
  showForm.value = false
  isEditing.value = false
  editingId.value = null
  formError.value = ''
}

// ---------------------------------------------------------------------------
// SALVARE ȘI ȘTERGERE
// ---------------------------------------------------------------------------
const saveItem = async () => {
  if (saving.value) return

  form.value.customName = form.value.customName.trim()
  if (!form.value.customName) {
    formError.value = 'Give the piece a name before saving.'
    return
  }
  if (!form.value.fabric) {
    formError.value = 'Choose a material.'
    return
  }

  syncFormColorString()
  saving.value = true
  formError.value = ''

  const editing = isEditing.value && editingId.value

  try {
    const saved = editing
      ? await wardrobeApi.update(editingId.value, { ...form.value, price: parsePrice(form.value.price) })
      : await wardrobeApi.create({ ...form.value, price: parsePrice(form.value.price) })

    // Poza: se urcă după ce piesa există (avem nevoie de id-ul ei)
    let photoProblem = ''
    if (pendingPhoto.value) {
      try {
        await wardrobeApi.setPhoto(saved.id, { mimeType: pendingPhoto.value.mimeType, data: pendingPhoto.value.data })
      } catch (err) {
        photoProblem = ` (photo not uploaded: ${err.message})`
      }
    } else if (removePhotoOnSave.value && editing && editingItem.value?.photoVersion) {
      try {
        await wardrobeApi.removePhoto(saved.id)
      } catch (err) {
        photoProblem = ` (photo not removed: ${err.message})`
      }
    }

    const savedName = form.value.customName
    closeForm({ force: true })
    await fetchWardrobe({ silent: true })
    triggerToast((editing ? `Updated "${savedName}"` : `Added "${savedName}" to your archive`) + photoProblem)
  } catch (err) {
    console.error('Could not save garment:', err)
    formError.value = err.message || 'The piece could not be saved. Check the connection and try again.'
  } finally {
    saving.value = false
  }
}

const requestDelete = (id) => {
  deleteError.value = ''
  pendingDeleteId.value = id
}

const cancelDelete = () => {
  pendingDeleteId.value = null
}

const confirmDelete = async (id) => {
  deleteError.value = ''
  const target = wardrobeItems.value.find(i => i.id === id)
  try {
    await wardrobeApi.remove(id)
    wardrobeItems.value = wardrobeItems.value.filter(i => i.id !== id)
    pendingDeleteId.value = null
    if (target) triggerToast(`Removed "${itemName(target)}"`)
  } catch (err) {
    console.error('Could not delete garment:', err)
    deleteError.value = 'The piece could not be removed. Please try again.'
  }
}

// ---------------------------------------------------------------------------
// TASTATURĂ ȘI CICLU DE VIAȚĂ
// ---------------------------------------------------------------------------
const onKeydown = (event) => {
  // Cmd+K / Ctrl+K pentru focus pe căutare
  if ((event.metaKey || event.ctrlKey) && event.key.toLowerCase() === 'k') {
    event.preventDefault()
    searchInputRef.value?.focus()
    return
  }

  if (event.key !== 'Escape') return
  if (showForm.value) {
    closeForm()
  } else if (pendingDeleteId.value !== null) {
    cancelDelete()
  }
}

onMounted(() => {
  fetchWardrobe()
  fetchOutfits()
  window.addEventListener('keydown', onKeydown)
})

onUnmounted(() => {
  window.removeEventListener('keydown', onKeydown)
  if (toastTimeout) clearTimeout(toastTimeout)
})
</script>

<template>
  <div class="wardrobe-page">
    <!-- Toast Notification -->
    <Transition name="toast-fade">
      <div v-if="toastMessage" class="toast-banner" role="status" aria-live="polite">
        <span class="toast-dot" aria-hidden="true"></span>
        {{ toastMessage }}
      </div>
    </Transition>

    <!-- Antet -->
    <header class="wardrobe-hero">
      <div class="hero-content">
        <span class="eyebrow">PRIVATE ARCHIVE &bull; DIGITAL CLOSET</span>
        <h1 class="page-title">My Sartorial Wardrobe</h1>
        <p class="page-subtitle">
          Organize your personal collection by silhouette, noble fabrics, visual patterns, multi-tonal palettes, and seasonality.
        </p>
      </div>

      <div class="hero-actions">
        <button type="button" class="stylist-cta-btn" @click="showAudit = true">
          CAPSULE AUDIT
        </button>
        <button type="button" class="stylist-cta-btn" @click="showJournal = true">
          OUTFIT JOURNAL ({{ outfitLogs.length }})
        </button>
        <RouterLink to="/ai-stylist" class="stylist-cta-btn">ASK AI STYLIST &rarr;</RouterLink>
        <RouterLink to="/buy-check" class="stylist-cta-btn">SHOULD I BUY IT?</RouterLink>
        <RouterLink to="/wishlist" class="stylist-cta-btn">WISHLIST</RouterLink>
        <RouterLink to="/insights" class="stylist-cta-btn">INSIGHTS</RouterLink>
        <RouterLink to="/recreate" class="stylist-cta-btn">RECREATE A LOOK</RouterLink>
        <button type="button" class="stylist-cta-btn scan-cta" @click="startScanFromHero">&#10022; SCAN A PIECE WITH AI</button>
        <RouterLink to="/add-pieces" class="stylist-cta-btn">ADD SEVERAL AT ONCE</RouterLink>
        <button type="button" class="add-piece-btn" @click="openCreateForm">+ ADD GARMENT</button>
      </div>
    </header>

    <!-- Categorii: bară orizontală, fixată sus la scroll -->
    <section class="category-bar" aria-label="Wardrobe categories">
      <div class="category-chips">
        <button
          v-for="cat in categoryCards"
          :key="cat.id"
          type="button"
          :class="['category-chip', selectedCategory === cat.id ? 'is-active' : '']"
          :aria-pressed="String(selectedCategory === cat.id)"
          @click="selectedCategory = cat.id"
        >
          <span class="chip-name">{{ cat.name }}</span>
          <span class="chip-count">{{ categoryCounts[cat.id] }}</span>
        </button>
      </div>
    </section>

    <!-- Căutare, filtre rapide și sortare -->
    <section class="toolbar">
      <div class="search-field">
        <label for="wardrobe-search" class="visually-hidden">Search your wardrobe</label>
        <input
          id="wardrobe-search"
          ref="searchInputRef"
          v-model="searchQuery"
          type="text"
          placeholder="Search by name, color, fabric, pattern... (Ctrl+K)"
          autocomplete="off"
        />
        <button
          v-if="searchQuery"
          type="button"
          class="clear-search-btn"
          aria-label="Clear search"
          @click="searchQuery = ''"
        >
          &times;
        </button>
      </div>

      <div class="toolbar-controls">
        <div class="sort-field">
          <label for="wardrobe-season-filter">Season</label>
          <select id="wardrobe-season-filter" v-model="selectedSeasonFilter">
            <option value="ALL">All seasons</option>
            <option value="Spring">Spring</option>
            <option value="Summer">Summer</option>
            <option value="Autumn">Autumn</option>
            <option value="Winter">Winter</option>
            <option value="All-Season">Year-round only</option>
          </select>
        </div>

        <div class="sort-field">
          <label for="wardrobe-sort">Sort</label>
          <select id="wardrobe-sort" v-model="sortBy">
            <option value="newest">Newest first</option>
            <option value="name">Name (A–Z)</option>
            <option value="default">Archive order</option>
          </select>
        </div>
      </div>
    </section>

    <!-- Filtru rapid pe culorile din garderobă -->
    <section v-if="activeWardrobeColors.length > 0" class="color-filter-strip" aria-label="Filter by palette">
      <span class="strip-label">PALETTE:</span>
      <div class="strip-dots">
        <button
          v-for="col in activeWardrobeColors"
          :key="col.name"
          type="button"
          :class="['filter-dot-btn', selectedColorFilter === col.name ? 'is-selected' : '']"
          :title="`${col.name} (${col.count})`"
          :aria-pressed="String(selectedColorFilter === col.name)"
          @click="toggleColorFilter(col.name)"
        >
          <span class="filter-dot-swatch" :style="{ backgroundColor: col.hex }"></span>
          <span class="filter-dot-name">{{ col.name }}</span>
        </button>
      </div>
      <button v-if="hasActiveFilters" type="button" class="reset-inline-btn" @click="clearFilters">
        Reset all filters
      </button>
    </section>

    <!-- Erori -->
    <div v-if="loadError" class="notice notice-error" role="alert">
      <span>{{ loadError }}</span>
      <button type="button" class="notice-action" @click="fetchWardrobe()">Retry</button>
    </div>
    <div v-if="deleteError" class="notice notice-error" role="alert">
      <span>{{ deleteError }}</span>
    </div>

    <!-- Lista de piese -->
    <main class="wardrobe-container">
      <!-- garderoba demo: se vede clar și se scoate dintr-o apăsare -->
      <div v-if="sampleCount" class="sample-banner">
        <div>
          <p class="sample-title">You're trying the sample wardrobe</p>
          <p class="sample-sub">{{ sampleCount }} pieces are marked SAMPLE. Add your own clothes, then remove them with one click.</p>
        </div>
        <div class="sample-actions">
          <RouterLink to="/add-pieces" class="add-piece-btn">ADD MY CLOTHES</RouterLink>
          <button type="button" class="sample-remove" :disabled="sampleBusy" @click="removeSamples">{{ sampleBusy ? 'REMOVING…' : 'REMOVE SAMPLES' }}</button>
        </div>
      </div>

      <div class="section-divider">
        <span class="divider-title">
          {{ selectedCategory === 'ALL' ? 'All archived garments' : selectedCategory + ' collection' }}
          <template v-if="selectedColorFilter !== 'ALL'"> &bull; {{ selectedColorFilter }}</template>
          <template v-if="selectedSeasonFilter !== 'ALL'"> &bull; {{ selectedSeasonFilter }}</template>
        </span>
        <span class="divider-count">
          {{ visibleItems.length }} {{ visibleItems.length === 1 ? 'item' : 'items' }}
        </span>
      </div>

      <div v-if="loading" class="empty-state" role="status">
        <p>Loading your sartorial archive...</p>
      </div>

      <div v-else-if="wardrobeItems.length === 0 && !loadError" class="empty-state">
        <h3 class="empty-title">Your archive is empty</h3>
        <p class="empty-desc">
          Add your clothes (several in one photo works too), or explore RetroFIT first with a sample wardrobe of 26 classic pieces.
        </p>
        <div class="empty-actions">
          <RouterLink to="/add-pieces" class="add-piece-btn">+ ADD MY CLOTHES</RouterLink>
          <button type="button" class="sample-remove" :disabled="sampleBusy" @click="addSample">{{ sampleBusy ? 'ADDING…' : 'TRY A SAMPLE WARDROBE' }}</button>
        </div>
      </div>

      <div v-else-if="visibleItems.length === 0 && hasActiveFilters" class="empty-state">
        <h3 class="empty-title">Nothing matches</h3>
        <p class="empty-desc">Try a different search, or clear the filters to see the whole archive.</p>
        <button type="button" class="add-piece-btn" @click="clearFilters">CLEAR FILTERS</button>
      </div>

      <div v-else-if="visibleItems.length === 0 && !loadError" class="empty-state">
        <h3 class="empty-title">No garments in this section yet</h3>
        <p class="empty-desc">
          Add pieces to your <strong>{{ selectedCategory === 'ALL' ? 'Wardrobe' : selectedCategory }}</strong>
          collection so the Stylist can integrate them into your outfits.
        </p>
        <button type="button" class="add-piece-btn" @click="openCreateForm">+ ADD GARMENT HERE</button>
      </div>

      <TransitionGroup v-else name="card-list" tag="div" class="garment-grid">
        <article v-for="item in visibleItems" :key="item.id" class="garment-card">
          <button type="button" class="card-visual" title="Edit this piece" @click="openEditForm(item)">
            <GarmentTile :icon="tileIcon(item)" :swatches="parseSavedColors(itemColor(item))" :photo="photoUrl(item)" :ratio="1.45" />
          </button>
      <div class="card-top">
        <span class="card-category">{{ itemCategory(item) }}</span>
        <div style="display: flex; gap: 0.4rem; align-items: center;">
           <span v-if="item.sample" class="card-season sample-badge">Sample</span>
           <span v-if="item.inLaundry" class="card-season laundry-badge">In the laundry</span>
           <span class="card-season">
              {{ wearCounts[item.id] ? `Worn ${wearCounts[item.id]}×` : 'Unworn' }}
          </span>
          <span class="card-season">{{ itemSeason(item) }}</span>
       </div>
    </div>
          <h3 class="card-title">{{ itemName(item) }}</h3>

          <div class="specs-list">
            <div class="spec-row">
              <span class="spec-label">COLOR(S)</span>
              <span class="spec-value color-val">
                <span class="multi-dot-stack" aria-hidden="true">
                  <span
                    v-for="(colObj, cIdx) in parseSavedColors(itemColor(item))"
                    :key="cIdx"
                    class="color-dot"
                    :style="{ backgroundColor: colObj.hex }"
                  ></span>
                </span>
                {{ formatColorNamesOnly(itemColor(item)) }}
              </span>
            </div>

            <div class="spec-row">
              <span class="spec-label">MATERIAL / FABRIC</span>
              <span class="spec-value">{{ itemFabric(item) }}</span>
            </div>

            <div class="spec-row">
              <span class="spec-label">PATTERN / PRINT</span>
              <span class="spec-value">{{ itemPattern(item) }}</span>
            </div>

            <div class="spec-row">
              <span class="spec-label">{{ getCardFitLabel(itemCategory(item)) }}</span>
              <span class="spec-value">{{ itemFit(item) }}</span>
            </div>
          </div>

          <p v-if="item.notes" class="card-notes">“{{ item.notes }}”</p>

          <!-- Confirmare înainte de ștergere -->
          <div v-if="pendingDeleteId === item.id" class="confirm-row" role="group" aria-label="Confirm removal">
            <span class="confirm-text">Remove this piece?</span>
            <div class="confirm-btns">
              <button type="button" class="action-btn delete-btn" @click="confirmDelete(item.id)">YES, REMOVE</button>
              <button type="button" class="action-btn edit-btn" @click="cancelDelete">CANCEL</button>
            </div>
          </div>

          <div v-else class="card-actions">
            <button
              type="button"
              class="action-btn style-btn"
              title="Ask AI Stylist to build an outfit with this piece"
              @click="askStylistAboutItem(item)"
            >
              STYLE &rarr;
            </button>
            <button
                type="button"
                class="action-btn style-btn"
                @click="toggleSelectForOutfit(item.id)"
              >
                {{ selectedForOutfitIds.includes(item.id) ? '✓ IN OUTFIT' : '+ OUTFIT' }}
            </button>
            <button
              type="button"
              class="action-btn style-btn"
              :title="item.inLaundry ? 'Mark it clean — Today can suggest it again' : 'In the wash — Today will skip it'"
              @click="toggleLaundry(item)"
            >
              {{ item.inLaundry ? '✓ CLEAN' : 'LAUNDRY' }}
            </button>
            <div class="card-crud-actions">
              <button
                type="button"
                class="action-btn edit-btn"
                title="Create a similar piece"
                @click="openDuplicateForm(item)"
              >
                CLONE
              </button>
              <button type="button" class="action-btn edit-btn" @click="openEditForm(item)">EDIT</button>
              <button type="button" class="action-btn delete-btn" @click="requestDelete(item.id)">REMOVE</button>
            </div>
          </div>
        </article>
      </TransitionGroup>
    </main>

    <!-- Formular: adăugare și editare -->
    <Transition name="modal-fade">
      <div v-if="showForm" class="modal-backdrop" @click.self="closeForm()">
        <div class="form-card" role="dialog" aria-modal="true" aria-labelledby="garment-form-title">
          <div class="form-header">
            <span class="form-eyebrow">{{ isEditing ? 'TAILORING ALTERATION' : 'NEW ARCHIVE ENTRY' }}</span>
            <h2 id="garment-form-title" class="form-title">
              {{ isEditing ? 'Edit garment' : 'Add to wardrobe' }}
            </h2>
          </div>

          <form class="garment-form" novalidate @submit.prevent="saveItem">
            <!-- Poza piesei + scanare cu AI -->
            <section class="photo-panel">
              <div class="photo-preview">
                <GarmentTile
                  size="lg"
                  :icon="garmentIcon(form.category, form.fit, form.customName)"
                  :swatches="selectedColors"
                  :photo="formPhoto"
                  :ratio="1"
                />
                <div v-if="scanning" class="scan-overlay">
                  <span class="scan-spinner" aria-hidden="true"></span>
                  <strong>Identifying the piece…</strong>
                  <span>Reading the color, fabric, pattern and fit.</span>
                </div>
              </div>
              <div class="photo-side">
                <span class="form-eyebrow">PHOTO &amp; AI SCAN</span>
                <p class="photo-text">
                  Upload a real photo of the piece from your computer — it replaces the drawing in your wardrobe.
                  Or let the AI recognise the piece and fill in the form for you.
                </p>
                <button type="button" class="scan-btn" :disabled="scanning" @click="scanInForm">
                  &#10022; {{ scanning ? 'SCANNING…' : 'SCAN WITH AI' }}
                </button>
                <div class="photo-btns">
                  <button type="button" class="cancel-btn" :disabled="scanning" @click="pickFormPhoto">
                    {{ formPhoto ? 'CHANGE PHOTO' : 'UPLOAD PHOTO' }}
                  </button>
                  <button v-if="formPhoto && !scanning" type="button" class="cancel-btn remove-photo-btn" @click="clearFormPhoto">
                    REMOVE PHOTO
                  </button>
                </div>
                <p v-if="scanNote" class="scan-note">&#10022; {{ scanNote }}</p>
              </div>
            </section>

            <div class="form-grid">
              <!-- Nume -->
              <div class="field-group full-width">
                <label for="garment-name">Garment name *</label>
                <input
                  id="garment-name"
                  v-model="form.customName"
                  type="text"
                  maxlength="120"
                  autocomplete="off"
                  placeholder="ex: Pantaloni Pinstripe Navy, Loafers Suede Maro, Ceas Fossil..."
                />
              </div>

              <!-- Categorie și material -->
              <div class="field-group">
                <label for="garment-category">Category</label>
                <select id="garment-category" v-model="form.category" @change="onCategoryChange">
                  <option v-for="cat in categoryOptions" :key="cat" :value="cat">{{ cat }}</option>
                </select>
              </div>

              <div class="field-group">
                <label for="garment-fabric">Material / fabric</label>
                <select id="garment-fabric" v-model="form.fabric">
                  <option v-for="fab in fabricOptions" :key="fab" :value="fab">{{ fab }}</option>
                </select>
              </div>

              <!-- Culori -->
              <fieldset class="field-group full-width fieldset-reset">
                <legend class="field-legend">Colors (up to 3)</legend>

                <div class="color-header-row">
                  <span class="hint">The first color is the main one. Pick a swatch or use the color wheel for a custom shade.</span>
                  <button
                    v-if="selectedColors.length < 3"
                    type="button"
                    class="add-color-slot-btn"
                    @click="addColorSlot"
                  >
                    + ADD {{ selectedColors.length === 1 ? 'SECOND' : 'THIRD' }} COLOR
                  </button>
                </div>

                <div class="color-picker-panel">
                  <div class="color-slots-bar" role="group" aria-label="Selected colors">
                    <div
                      v-for="(col, idx) in selectedColors"
                      :key="idx"
                      :class="['color-slot-chip', activeColorIndex === idx ? 'is-editing' : '']"
                    >
                      <button
                        type="button"
                        class="slot-select"
                        :aria-pressed="String(activeColorIndex === idx)"
                        @click="activeColorIndex = idx"
                      >
                        <span class="slot-dot" :style="{ backgroundColor: col.hex }" aria-hidden="true"></span>
                        <span class="slot-text">
                          <span class="slot-role">{{ idx === 0 ? 'PRIMARY' : idx === 1 ? 'SECONDARY' : 'ACCENT' }}</span>
                          <strong class="slot-name">{{ col.name }}</strong>
                        </span>
                      </button>
                      <button
                        v-if="selectedColors.length > 1"
                        type="button"
                        class="remove-slot-btn"
                        :aria-label="`Remove ${col.name}`"
                        title="Remove this color"
                        @click="removeColorSlot(idx)"
                      >
                        &times;
                      </button>
                    </div>
                  </div>

                  <div class="color-wheel-row">
                    <label class="color-wheel-trigger" title="Open the color wheel">
                      <span class="visually-hidden">Custom shade for the {{ slotLabel }}</span>
                      <input
                        type="color"
                        :value="activeHex"
                        class="hidden-color-input"
                        @input="onColorWheelChange"
                      />
                      <span class="wheel-ring" aria-hidden="true"></span>
                      <span class="wheel-center" :style="{ backgroundColor: activeHex }" aria-hidden="true"></span>
                    </label>

                    <div class="selected-color-info">
                      <span class="color-info-tag">EDITING THE {{ slotLabel.toUpperCase() }}</span>
                      <strong class="color-name-preview">{{ colorSummary }}</strong>
                    </div>
                  </div>

                  <div class="swatches-row" role="group" aria-label="Preset colors">
                    <button
                      v-for="c in sartorialPalette"
                      :key="c.name"
                      type="button"
                      :class="['swatch-btn', isPresetActive(c.hex) ? 'active' : '']"
                      :style="{ backgroundColor: c.hex }"
                      :title="c.name"
                      :aria-label="c.name"
                      :aria-pressed="String(isPresetActive(c.hex))"
                      @click="selectPresetColor(c)"
                    ></button>
                  </div>
                </div>
              </fieldset>

              <!-- Pattern -->
              <fieldset class="field-group full-width fieldset-reset">
                <legend class="field-legend">Pattern / print</legend>
                <div class="pattern-visual-grid">
                  <button
                    v-for="pat in patternOptions"
                    :key="pat.id"
                    type="button"
                    :class="['pattern-card', form.pattern === pat.id ? 'selected' : '']"
                    :aria-pressed="String(form.pattern === pat.id)"
                    @click="form.pattern = pat.id"
                  >
                    <span :class="['pattern-swatch', pat.cssClass]" aria-hidden="true">
                      <svg v-if="pat.id === 'Floral'" viewBox="0 0 40 40" class="floral-svg">
                        <circle cx="20" cy="20" r="3.5" fill="#c5a880" />
                        <circle cx="20" cy="11" r="4" fill="#1B2D1E" opacity="0.75" />
                        <circle cx="20" cy="29" r="4" fill="#1B2D1E" opacity="0.75" />
                        <circle cx="11" cy="20" r="4" fill="#1B2D1E" opacity="0.75" />
                        <circle cx="29" cy="20" r="4" fill="#1B2D1E" opacity="0.75" />
                      </svg>
                    </span>
                    <span class="pattern-meta">
                      <span class="pattern-name">{{ pat.name }}</span>
                      <span class="pattern-hint">{{ pat.hint }}</span>
                    </span>
                  </button>
                </div>
              </fieldset>

              <!-- Fit / stil / tip accesoriu -->
              <div class="field-group full-width">
                <label for="garment-fit">{{ fitFieldLabel }}</label>
                <select id="garment-fit" v-model="form.fit">
                  <option v-for="f in fitOptions" :key="f" :value="f">{{ f }}</option>
                </select>
              </div>

              <!-- Sezoane -->
              <fieldset class="field-group full-width fieldset-reset">
                <legend class="field-legend">Seasons</legend>
                <div class="season-label-row">
                  <span class="hint">Select one or more seasons.</span>
                  <button
                    type="button"
                    :class="['all-season-chip', isAllSeason ? 'active' : '']"
                    :aria-pressed="String(isAllSeason)"
                    @click="selectAllSeasons"
                  >
                    ✓ ALL SEASONS
                  </button>
                </div>

                <div class="season-pills">
                  <button
                    v-for="s in seasons"
                    :key="s"
                    type="button"
                    :class="['season-pill', isSeasonSelected(s) ? 'selected' : '']"
                    :aria-pressed="String(isSeasonSelected(s))"
                    @click="toggleSeason(s)"
                  >
                    <span class="pill-check" aria-hidden="true">{{ isSeasonSelected(s) ? '●' : '○' }}</span>
                    {{ s }}
                  </button>
                </div>
                <span class="season-helper">
                  For basics (tees, shirts, jeans, watches) worn all year or layered, keep <strong>All seasons</strong> selected.
                </span>
              </fieldset>

              <!-- Prețul (opțional): pentru cost per wear real în Insights -->
              <div class="field-group full-width">
                <label for="garment-price">Price in lei (optional)</label>
                <input id="garment-price" v-model="form.price" type="text" inputmode="decimal" placeholder="ex: 349 — used for real cost per wear" />
              </div>

              <!-- Notițe -->
              <div class="field-group full-width">
                <label for="garment-notes">Notes (optional)</label>
                <textarea
                  id="garment-notes"
                  v-model="form.notes"
                  rows="2"
                  placeholder="ex: Purtați high-waisted, merg impecabil cu loafers din Suede maro..."
                ></textarea>
              </div>
            </div>

            <p v-if="formError" class="form-error" role="alert">{{ formError }}</p>

            <div class="form-footer">
              <button type="button" class="cancel-btn" @click="closeForm()">CANCEL</button>
              <button type="submit" class="save-btn" :disabled="saving">
                {{ saving ? 'SAVING...' : isEditing ? 'SAVE ALTERATIONS' : 'ADD TO ARCHIVE' }}
              </button>
            </div>
          </form>
        </div>
      </div>
    </Transition>
  </div>
  <WardrobeAuditModal
  v-if="showAudit"
  :items="wardrobeItems"
  :palette="sartorialPalette"
  @close="showAudit = false"
  @add-suggested="handleAddSuggestedCategory"
/>
<div v-if="selectedForOutfitIds.length > 0" class="outfit-dock">
  <span><strong>{{ selectedForOutfitIds.length }}</strong> piece(s) selected for outfit</span>
  <div style="display: flex; gap: 0.8rem;">
    <button type="button" class="cancel-btn" @click="selectedForOutfitIds = []">CLEAR</button>
    <button type="button" class="add-piece-btn" @click="showJournal = true">
      LOG OUTFIT TODAY &rarr;
    </button>
  </div>
</div>

<OutfitJournalModal
  v-if="showJournal"
  :outfits="outfitLogs"
  :selected-items="selectedOutfitItems"
  :palette="sartorialPalette"
  :saving="savingOutfit"
  @close="showJournal = false"
  @save-outfit="handleSaveOutfit"
  @delete-outfit="handleDeleteOutfit"
  @remove-selected="toggleSelectForOutfit"
/>
</template>

<style scoped>
.wardrobe-page {
  --bg-cream: #e7dac5;
  --bg-card: #ece0cc;
  --green-deep: #1B2D1E;
  --brown-muted: #5b4d36;
  --border-subtle: rgba(69, 58, 38, 0.16);
  --danger: #7a2828;

  min-height: calc(100vh - 5rem);
  background-color: var(--bg-cream);
  color: var(--green-deep);
  padding: 3rem 6% 5rem;
  box-sizing: border-box;
}

.visually-hidden {
  position: absolute;
  width: 1px;
  height: 1px;
  padding: 0;
  margin: -1px;
  overflow: hidden;
  clip: rect(0, 0, 0, 0);
  white-space: nowrap;
  border: 0;
}

/* ---------- Toast ---------- */
.toast-banner {
  position: fixed;
  bottom: 2rem;
  right: 2rem;
  z-index: 1200;
  display: flex;
  align-items: center;
  gap: 0.65rem;
  background-color: var(--green-deep);
  color: #f3ead9;
  padding: 0.85rem 1.35rem;
  border-radius: 8px;
  font-family: var(--font-sans);
  font-size: 0.84rem;
  letter-spacing: 0.04em;
  box-shadow: 0 16px 32px -8px rgba(0, 0, 0, 0.35);
}

.toast-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background-color: #c5a880;
}

.toast-fade-enter-active,
.toast-fade-leave-active {
  transition: opacity 0.25s ease, transform 0.25s ease;
}
.toast-fade-enter-from,
.toast-fade-leave-to {
  opacity: 0;
  transform: translateY(10px);
}

/* ---------- Antet ---------- */
.wardrobe-hero {
  display: flex;
  justify-content: space-between;
  align-items: flex-end;
  gap: 2rem;
  padding-bottom: 2.2rem;
  border-bottom: 1px solid var(--border-subtle);
  flex-wrap: wrap;
}

.eyebrow {
  display: block;
  font-family: var(--font-sans);
  font-size: 0.72rem;
  letter-spacing: 0.24em;
  color: var(--brown-muted);
  margin-bottom: 0.6rem;
}

.page-title {
  font-family: var(--font-serif);
  font-size: 2.7rem;
  font-weight: 400;
  font-style: italic;
  margin: 0 0 0.6rem 0;
  color: var(--green-deep);
}

.page-subtitle {
  font-family: var(--font-sans);
  font-size: 0.95rem;
  line-height: 1.6;
  color: var(--brown-muted);
  max-width: 42rem;
  margin: 0;
}

.hero-actions {
  display: flex;
  gap: 1rem;
  align-items: center;
  flex-wrap: wrap;
}

.add-piece-btn,
.stylist-cta-btn {
  font-family: var(--font-sans);
  font-size: 0.75rem;
  border-radius: 6px;
  cursor: pointer;
  transition: all 0.25s ease;
}

.add-piece-btn {
  background-color: var(--green-deep);
  color: #f3ead9;
  border: 1px solid var(--green-deep);
  padding: 0.9rem 1.6rem;
  letter-spacing: 0.18em;
}

.add-piece-btn:hover {
  background-color: #263e2a;
}

.stylist-cta-btn {
  text-decoration: none;
  color: var(--green-deep);
  border: 1px solid var(--brown-muted);
  padding: 0.9rem 1.5rem;
  letter-spacing: 0.16em;
}

.stylist-cta-btn:hover {
  background-color: rgba(69, 58, 38, 0.08);
}

/* ---------- Bara de categorii ---------- */
.category-bar {
  position: sticky;
  top: 0;
  z-index: 20;
  background-color: var(--bg-cream);
  padding: 1.1rem 0 0.9rem;
  margin-bottom: 0.4rem;
}

.category-chips {
  display: flex;
  gap: 0.55rem;
  overflow-x: auto;
  padding-bottom: 0.3rem;
  scrollbar-width: thin;
}

.category-chip {
  display: inline-flex;
  align-items: center;
  gap: 0.55rem;
  flex-shrink: 0;
  padding: 0.5rem 0.9rem;
  background-color: #e6d8c3;
  border: 1px solid rgba(69, 58, 38, 0.18);
  border-radius: 999px;
  color: var(--green-deep);
  font-family: var(--font-sans);
  font-size: 0.82rem;
  cursor: pointer;
  transition: background-color 0.2s ease, color 0.2s ease, transform 0.15s ease;
}

.category-chip:hover {
  background-color: #dfd0b8;
}

.category-chip.is-active {
  background-color: var(--green-deep);
  border-color: var(--green-deep);
  color: #f3ead9;
}

.chip-count {
  font-size: 0.7rem;
  font-weight: 600;
  padding: 0.12rem 0.5rem;
  border-radius: 999px;
  background-color: rgba(27, 45, 30, 0.1);
}

.category-chip.is-active .chip-count {
  background-color: rgba(243, 234, 217, 0.18);
}

/* ---------- Căutare și sortare ---------- */
.toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 1rem;
  flex-wrap: wrap;
  margin-bottom: 1rem;
}

.search-field {
  position: relative;
  flex: 1 1 320px;
  max-width: 34rem;
}

.search-field input,
.sort-field select {
  width: 100%;
  box-sizing: border-box;
  background-color: #f3ead9;
  border: 1px solid var(--border-subtle);
  border-radius: 6px;
  padding: 0.7rem 2.2rem 0.7rem 0.9rem;
  font-family: var(--font-sans);
  font-size: 0.9rem;
  color: var(--green-deep);
  outline: none;
}

.search-field input:focus,
.sort-field select:focus {
  border-color: var(--green-deep);
}

.clear-search-btn {
  position: absolute;
  right: 0.6rem;
  top: 50%;
  transform: translateY(-50%);
  background: none;
  border: none;
  font-size: 1.2rem;
  line-height: 1;
  color: var(--brown-muted);
  cursor: pointer;
  padding: 0.2rem 0.4rem;
}

.clear-search-btn:hover {
  color: var(--green-deep);
}

.toolbar-controls {
  display: flex;
  align-items: center;
  gap: 1.2rem;
  flex-wrap: wrap;
}

.sort-field {
  display: flex;
  align-items: center;
  gap: 0.55rem;
  font-family: var(--font-sans);
  font-size: 0.72rem;
  letter-spacing: 0.12em;
  text-transform: uppercase;
  color: var(--brown-muted);
}

.sort-field select {
  width: auto;
  padding-right: 0.9rem;
  text-transform: none;
  letter-spacing: normal;
}

/* ---------- Filtru rapid paletă culori ---------- */
.color-filter-strip {
  display: flex;
  align-items: center;
  gap: 0.75rem;
  flex-wrap: wrap;
  margin-bottom: 1.5rem;
  padding: 0.65rem 0.9rem;
  background-color: rgba(243, 234, 217, 0.55);
  border: 1px solid var(--border-subtle);
  border-radius: 8px;
}

.strip-label {
  font-family: var(--font-sans);
  font-size: 0.65rem;
  font-weight: 700;
  letter-spacing: 0.16em;
  color: var(--brown-muted);
}

.strip-dots {
  display: flex;
  align-items: center;
  gap: 0.45rem;
  flex-wrap: wrap;
  flex: 1;
}

.filter-dot-btn {
  display: inline-flex;
  align-items: center;
  gap: 0.4rem;
  padding: 0.25rem 0.65rem 0.25rem 0.35rem;
  background-color: #f3ead9;
  border: 1px solid var(--border-subtle);
  border-radius: 999px;
  cursor: pointer;
  font-family: var(--font-sans);
  font-size: 0.74rem;
  color: var(--green-deep);
  transition: all 0.18s ease;
}

.filter-dot-btn:hover {
  border-color: var(--green-deep);
}

.filter-dot-btn.is-selected {
  background-color: var(--green-deep);
  border-color: var(--green-deep);
  color: #f3ead9;
}

.filter-dot-swatch {
  width: 13px;
  height: 13px;
  border-radius: 50%;
  border: 1px solid rgba(0, 0, 0, 0.25);
  flex-shrink: 0;
}

.reset-inline-btn {
  background: none;
  border: none;
  font-family: var(--font-sans);
  font-size: 0.72rem;
  letter-spacing: 0.08em;
  color: var(--danger);
  text-decoration: underline;
  cursor: pointer;
  padding: 0.2rem 0.4rem;
}

/* ---------- Notificări ---------- */
.notice {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 1rem;
  padding: 0.85rem 1.1rem;
  border-radius: 8px;
  font-family: var(--font-sans);
  font-size: 0.85rem;
  margin-bottom: 1.4rem;
}

.notice-error {
  background-color: rgba(122, 40, 40, 0.1);
  border: 1px solid rgba(122, 40, 40, 0.3);
  color: var(--danger);
}

.notice-action {
  background: none;
  border: none;
  color: var(--danger);
  font-family: var(--font-sans);
  font-size: 0.75rem;
  letter-spacing: 0.12em;
  text-decoration: underline;
  cursor: pointer;
}

/* ---------- Divider ---------- */
.section-divider {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding-bottom: 0.9rem;
  margin-bottom: 1.6rem;
  border-bottom: 1px solid var(--border-subtle);
}

.divider-title {
  font-family: var(--font-sans);
  font-size: 0.75rem;
  font-weight: 700;
  letter-spacing: 0.18em;
  text-transform: uppercase;
  color: var(--brown-muted);
}

.divider-count {
  font-family: var(--font-sans);
  font-size: 0.72rem;
  letter-spacing: 0.14em;
  color: var(--brown-muted);
}

/* ---------- Carduri piese & Tranziții ---------- */
.garment-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(300px, 1fr));
  gap: 1.6rem;
  position: relative;
}

.card-list-move,
.card-list-enter-active,
.card-list-leave-active {
  transition: all 0.3s ease;
}

.card-list-enter-from,
.card-list-leave-to {
  opacity: 0;
  transform: translateY(12px);
}

.card-list-leave-active {
  position: absolute;
}

.garment-card {
  background-color: #f3ead9;
  border: 1px solid var(--border-subtle);
  border-radius: 12px;
  padding: 1.6rem;
  display: flex;
  flex-direction: column;
  transition: transform 0.25s ease, box-shadow 0.25s ease;
}

.garment-card:hover {
  transform: translateY(-3px);
  box-shadow: 0 18px 35px -15px rgba(27, 45, 30, 0.18);
}

.card-top {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 0.8rem;
  gap: 0.5rem;
}

.card-category {
  font-family: var(--font-sans);
  font-size: 0.65rem;
  letter-spacing: 0.2em;
  text-transform: uppercase;
  color: var(--brown-muted);
  font-weight: 600;
}

.laundry-badge {
  background-color: rgba(83, 104, 120, 0.16) !important;
  color: #3d5566 !important;
}

.card-season {
  font-family: var(--font-sans);
  font-size: 0.65rem;
  letter-spacing: 0.06em;
  padding: 0.25rem 0.65rem;
  border-radius: 4px;
  background-color: rgba(69, 58, 38, 0.09);
  color: var(--brown-muted);
  text-align: right;
}

.card-title {
  font-family: var(--font-serif);
  font-size: 1.38rem;
  font-weight: 500;
  color: var(--green-deep);
  margin: 0 0 1.2rem 0;
  line-height: 1.3;
}

.specs-list {
  border-top: 1px solid var(--border-subtle);
  border-bottom: 1px solid var(--border-subtle);
  padding: 0.9rem 0;
  margin-bottom: 1rem;
  display: flex;
  flex-direction: column;
  gap: 0.55rem;
}

.spec-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 0.75rem;
  font-family: var(--font-sans);
  font-size: 0.8rem;
}

.spec-label {
  color: var(--brown-muted);
  font-size: 0.68rem;
  letter-spacing: 0.14em;
}

.spec-value {
  color: var(--green-deep);
  font-weight: 600;
  text-align: right;
}

.color-val {
  display: flex;
  align-items: center;
  gap: 0.5rem;
}

.multi-dot-stack {
  display: inline-flex;
  align-items: center;
}

.color-dot {
  width: 14px;
  height: 14px;
  border-radius: 50%;
  border: 1.5px solid #f3ead9;
  box-shadow: 0 0 0 1px rgba(0, 0, 0, 0.2);
}

.color-dot + .color-dot {
  margin-left: -4px;
}

.card-notes {
  font-family: var(--font-serif);
  font-style: italic;
  font-size: 0.9rem;
  color: var(--brown-muted);
  margin: 0 0 1.1rem 0;
  line-height: 1.45;
}

.card-actions,
.confirm-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  flex-wrap: wrap;
  gap: 0.8rem;
  padding-top: 0.4rem;
  margin-top: auto;
}

.card-crud-actions,
.confirm-btns {
  display: flex;
  align-items: center;
  gap: 0.85rem;
}

.confirm-text {
  font-family: var(--font-sans);
  font-size: 0.8rem;
  color: var(--brown-muted);
}

.action-btn {
  background: none;
  border: none;
  font-family: var(--font-sans);
  font-size: 0.68rem;
  letter-spacing: 0.14em;
  cursor: pointer;
  padding: 0.3rem 0;
  border-bottom: 1px solid transparent;
  transition: all 0.2s;
}

.style-btn {
  color: var(--brown-muted);
  font-weight: 600;
}
.style-btn:hover {
  color: var(--green-deep);
  border-bottom-color: var(--green-deep);
}

.edit-btn {
  color: var(--green-deep);
}
.edit-btn:hover {
  border-bottom-color: var(--green-deep);
}

.delete-btn {
  color: var(--danger);
}
.delete-btn:hover {
  border-bottom-color: var(--danger);
}

/* ---------- Stări goale ---------- */
.empty-state {
  text-align: center;
  padding: 4.5rem 2rem;
  background-color: rgba(243, 234, 217, 0.55);
  border: 1px dashed var(--border-subtle);
  border-radius: 14px;
}

.empty-title {
  font-family: var(--font-serif);
  font-size: 1.65rem;
  margin: 0 0 0.6rem;
}

.empty-desc {
  font-family: var(--font-sans);
  color: var(--brown-muted);
  max-width: 32rem;
  margin: 0 auto 1.6rem;
  line-height: 1.6;
}

/* ---------- Modal ---------- */
.modal-fade-enter-active,
.modal-fade-leave-active {
  transition: opacity 0.22s ease;
}
.modal-fade-enter-from,
.modal-fade-leave-to {
  opacity: 0;
}

.modal-backdrop {
  position: fixed;
  inset: 0;
  background-color: rgba(27, 45, 30, 0.58);
  backdrop-filter: blur(6px);
  z-index: 1000;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 1.2rem;
  overflow-y: auto;
}

.form-card {
  background-color: #f3ead9;
  border: 1px solid var(--brown-muted);
  border-radius: 14px;
  width: 100%;
  max-width: 46rem;
  max-height: 92vh;
  overflow-y: auto;
  padding: 2rem 2.2rem;
  box-shadow: 0 30px 60px -15px rgba(0, 0, 0, 0.45);
  box-sizing: border-box;
}

.form-header {
  margin-bottom: 1.4rem;
  border-bottom: 1px solid var(--border-subtle);
  padding-bottom: 0.9rem;
}

.form-eyebrow {
  font-family: var(--font-sans);
  font-size: 0.65rem;
  letter-spacing: 0.22em;
  color: var(--brown-muted);
}

.form-title {
  font-family: var(--font-serif);
  font-size: 1.7rem;
  font-style: italic;
  margin: 0.3rem 0 0 0;
  color: var(--green-deep);
}

.form-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 1.1rem;
}

.full-width {
  grid-column: 1 / -1;
}

.field-group {
  display: flex;
  flex-direction: column;
  gap: 0.42rem;
  min-width: 0;
}

.fieldset-reset {
  border: none;
  margin: 0;
  padding: 0;
}

.field-group > label,
.field-legend {
  font-family: var(--font-sans);
  font-size: 0.68rem;
  letter-spacing: 0.14em;
  text-transform: uppercase;
  color: var(--brown-muted);
  font-weight: 600;
  padding: 0;
  margin-bottom: 0.42rem;
}

.field-group input[type="text"],
.field-group select,
.field-group textarea {
  background-color: var(--bg-cream);
  border: 1px solid var(--border-subtle);
  border-radius: 6px;
  padding: 0.72rem 0.9rem;
  font-family: var(--font-sans);
  font-size: 0.9rem;
  color: var(--green-deep);
  outline: none;
  box-sizing: border-box;
  width: 100%;
}

.field-group input[type="text"]:focus,
.field-group select:focus,
.field-group textarea:focus {
  border-color: var(--green-deep);
}

.field-group textarea {
  resize: vertical;
}

.hint {
  font-family: var(--font-sans);
  font-size: 0.72rem;
  color: var(--brown-muted);
  opacity: 0.9;
}

/* ---------- Culori ---------- */
.color-header-row,
.season-label-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  flex-wrap: wrap;
  gap: 0.5rem;
}

.add-color-slot-btn {
  background-color: var(--green-deep);
  color: #f3ead9;
  border: none;
  border-radius: 999px;
  padding: 0.28rem 0.85rem;
  font-family: var(--font-sans);
  font-size: 0.65rem;
  font-weight: 600;
  letter-spacing: 0.1em;
  cursor: pointer;
}

.color-picker-panel {
  background-color: var(--bg-cream);
  border: 1px solid var(--border-subtle);
  border-radius: 10px;
  padding: 1rem 1.1rem;
  display: flex;
  flex-direction: column;
  gap: 0.9rem;
}

.color-slots-bar {
  display: flex;
  flex-wrap: wrap;
  gap: 0.65rem;
}

.color-slot-chip {
  display: flex;
  align-items: center;
  gap: 0.2rem;
  background-color: #f3ead9;
  border: 1.5px solid var(--border-subtle);
  border-radius: 8px;
  transition: all 0.2s ease;
}

.color-slot-chip.is-editing {
  border-color: var(--green-deep);
  background-color: #fffaf0;
  box-shadow: 0 4px 12px -4px rgba(27, 45, 30, 0.25);
}

.slot-select {
  display: flex;
  align-items: center;
  gap: 0.6rem;
  padding: 0.45rem 0.4rem 0.45rem 0.8rem;
  background: none;
  border: none;
  cursor: pointer;
  text-align: left;
}

.slot-dot {
  width: 18px;
  height: 18px;
  border-radius: 50%;
  border: 1px solid rgba(0, 0, 0, 0.25);
  flex-shrink: 0;
}

.slot-text {
  display: flex;
  flex-direction: column;
  line-height: 1.15;
}

.slot-role {
  font-family: var(--font-sans);
  font-size: 0.56rem;
  letter-spacing: 0.14em;
  color: var(--brown-muted);
}

.slot-name {
  font-family: var(--font-sans);
  font-size: 0.78rem;
  color: var(--green-deep);
}

.remove-slot-btn {
  background: none;
  border: none;
  color: var(--danger);
  font-size: 1.05rem;
  line-height: 1;
  cursor: pointer;
  padding: 0 0.6rem 0 0.2rem;
}

.color-wheel-row {
  display: flex;
  align-items: center;
  gap: 1rem;
}

.color-wheel-trigger {
  position: relative;
  width: 48px;
  height: 48px;
  border-radius: 50%;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.18);
  transition: transform 0.2s ease;
  flex-shrink: 0;
}

.color-wheel-trigger:hover {
  transform: scale(1.07);
}

.hidden-color-input {
  position: absolute;
  inset: 0;
  opacity: 0;
  width: 100%;
  height: 100%;
  cursor: pointer;
}

.wheel-ring {
  position: absolute;
  inset: 0;
  border-radius: 50%;
  background: conic-gradient(
    #ff3b30, #ff9500, #ffcc00, #34c759, #00c7be,
    #007aff, #5856d6, #af52de, #ff2d55, #ff3b30
  );
  border: 2px solid rgba(27, 45, 30, 0.25);
}

.wheel-center {
  position: relative;
  width: 24px;
  height: 24px;
  border-radius: 50%;
  border: 2px solid #f3ead9;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.35);
}

.selected-color-info {
  display: flex;
  flex-direction: column;
  gap: 0.2rem;
}

.color-info-tag {
  font-family: var(--font-sans);
  font-size: 0.62rem;
  letter-spacing: 0.14em;
  color: var(--brown-muted);
}

.color-name-preview {
  font-family: var(--font-sans);
  font-size: 0.86rem;
  color: var(--green-deep);
}

.swatches-row {
  display: flex;
  flex-wrap: wrap;
  gap: 0.5rem;
  padding-top: 0.65rem;
  border-top: 1px dashed var(--border-subtle);
}

.swatch-btn {
  width: 24px;
  height: 24px;
  border-radius: 50%;
  border: 1.5px solid rgba(0, 0, 0, 0.22);
  cursor: pointer;
  transition: transform 0.15s ease, box-shadow 0.15s ease;
}

.swatch-btn:hover {
  transform: scale(1.15);
}

.swatch-btn.active {
  outline: 2px solid var(--green-deep);
  outline-offset: 2px;
  transform: scale(1.12);
}

/* ---------- Pattern ---------- */
.pattern-visual-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(135px, 1fr));
  gap: 0.7rem;
}

.pattern-card {
  background-color: var(--bg-cream);
  border: 1.5px solid var(--border-subtle);
  border-radius: 8px;
  padding: 0.55rem;
  display: flex;
  align-items: center;
  gap: 0.65rem;
  cursor: pointer;
  text-align: left;
  color: var(--green-deep);
  transition: all 0.2s ease;
}

.pattern-card:hover {
  border-color: var(--brown-muted);
  background-color: #dfd1ba;
}

.pattern-card.selected {
  background-color: var(--green-deep);
  border-color: var(--green-deep);
  color: #f3ead9;
  box-shadow: 0 8px 18px -8px rgba(27, 45, 30, 0.5);
}

.pattern-swatch {
  width: 42px;
  height: 42px;
  border-radius: 6px;
  border: 1px solid rgba(69, 58, 38, 0.3);
  flex-shrink: 0;
  overflow: hidden;
  display: flex;
  align-items: center;
  justify-content: center;
}

.pat-solid { background-color: #d6c5ad; }
.pat-pinstripe {
  background-color: #233142;
  background-image: repeating-linear-gradient(
    90deg, transparent, transparent 6px,
    rgba(243, 234, 217, 0.75) 6px, rgba(243, 234, 217, 0.75) 7px
  );
}
.pat-striped {
  background: repeating-linear-gradient(90deg, #f3ead9, #f3ead9 5px, #3d5245 5px, #3d5245 10px);
}
.pat-checked {
  background-color: #e5d7c1;
  background-image:
    linear-gradient(90deg, rgba(27, 45, 30, 0.45) 50%, transparent 50%),
    linear-gradient(rgba(69, 58, 38, 0.45) 50%, transparent 50%);
  background-size: 12px 12px;
}
.pat-herringbone {
  background-color: #d8c8b0;
  background-image:
    repeating-linear-gradient(45deg, rgba(27, 45, 30, 0.35) 0, rgba(27, 45, 30, 0.35) 2px, transparent 2px, transparent 6px),
    repeating-linear-gradient(-45deg, rgba(69, 58, 38, 0.35) 0, rgba(69, 58, 38, 0.35) 2px, transparent 2px, transparent 6px);
}
.pat-houndstooth {
  background-color: #f3ead9;
  background-image: conic-gradient(
    #1B2D1E 0deg 90deg, transparent 90deg 180deg,
    #1B2D1E 180deg 270deg, transparent 270deg 360deg
  );
  background-size: 10px 10px;
}
.pat-floral { background-color: #e6d7c0; }
.floral-svg { width: 34px; height: 34px; }

.pattern-meta {
  display: flex;
  flex-direction: column;
  gap: 0.12rem;
  min-width: 0;
}

.pattern-name {
  font-family: var(--font-sans);
  font-size: 0.78rem;
  font-weight: 700;
}

.pattern-hint {
  font-family: var(--font-sans);
  font-size: 0.64rem;
  color: var(--brown-muted);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.pattern-card.selected .pattern-hint {
  color: rgba(243, 234, 217, 0.78);
}

/* ---------- Sezoane ---------- */
.all-season-chip {
  background: transparent;
  border: 1px solid var(--border-subtle);
  border-radius: 999px;
  padding: 0.24rem 0.8rem;
  font-family: var(--font-sans);
  font-size: 0.65rem;
  font-weight: 600;
  letter-spacing: 0.1em;
  color: var(--brown-muted);
  cursor: pointer;
  transition: all 0.2s;
}

.all-season-chip.active,
.all-season-chip:hover {
  background-color: var(--green-deep);
  color: #f3ead9;
  border-color: var(--green-deep);
}

.season-pills {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 0.65rem;
}

.season-pill {
  padding: 0.68rem 0.5rem;
  background-color: var(--bg-cream);
  border: 1px solid var(--border-subtle);
  border-radius: 6px;
  font-family: var(--font-sans);
  font-size: 0.74rem;
  font-weight: 500;
  letter-spacing: 0.06em;
  color: var(--brown-muted);
  cursor: pointer;
  transition: all 0.2s;
  display: flex;
  align-items: center;
  justify-content: center;
}

.season-pill.selected {
  background-color: var(--green-deep);
  color: #f3ead9;
  border-color: var(--green-deep);
}

.pill-check {
  margin-right: 0.35rem;
  font-size: 0.7rem;
}

.season-helper {
  font-family: var(--font-sans);
  font-size: 0.72rem;
  color: var(--brown-muted);
  opacity: 0.85;
  margin-top: 0.15rem;
}

/* ---------- Footer formular ---------- */
.form-error {
  margin: 1rem 0 0;
  font-family: var(--font-sans);
  font-size: 0.82rem;
  color: var(--danger);
}

.form-footer {
  display: flex;
  justify-content: flex-end;
  gap: 1rem;
  margin-top: 1.5rem;
  padding-top: 1.1rem;
  border-top: 1px solid var(--border-subtle);
}

.cancel-btn {
  background: transparent;
  border: 1px solid var(--border-subtle);
  border-radius: 6px;
  padding: 0.8rem 1.5rem;
  font-family: var(--font-sans);
  font-size: 0.72rem;
  letter-spacing: 0.15em;
  color: var(--brown-muted);
  cursor: pointer;
}

.save-btn {
  background-color: var(--green-deep);
  color: #f3ead9;
  border: none;
  border-radius: 6px;
  padding: 0.8rem 1.8rem;
  font-family: var(--font-sans);
  font-size: 0.72rem;
  letter-spacing: 0.16em;
  cursor: pointer;
}

.save-btn:disabled {
  opacity: 0.6;
  cursor: wait;
}

/* ---------- Responsive ---------- */
@media (max-width: 960px) {
  .season-pills {
    grid-template-columns: repeat(2, 1fr);
  }
}

@media (max-width: 768px) {
  .wardrobe-page {
    padding: 2rem 4% 4rem;
  }
  .wardrobe-hero {
    flex-direction: column;
    align-items: flex-start;
  }
  .form-grid {
    grid-template-columns: 1fr;
  }
  .form-card {
    padding: 1.5rem 1.2rem;
  }
  .season-pills {
    grid-template-columns: repeat(2, 1fr);
  }
  .toolbar {
    flex-direction: column;
    align-items: stretch;
  }
  .sort-field select {
    width: 100%;
  }
}

/* garderoba demo */
.sample-banner {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 1.5rem;
  margin: 0 0 1.5rem;
  padding: 1.1rem 1.4rem;
  border: 1px dashed rgba(27, 45, 30, 0.3);
  border-radius: 1rem;
  background: rgba(229, 201, 155, 0.16);
}
.sample-title { margin: 0 0 0.25rem; font-family: 'Playfair Display', Georgia, serif; font-weight: 600; font-size: 1.15rem; color: #1b2d1e; }
.sample-sub { margin: 0; font-size: 0.9rem; color: #5c5244; }
.sample-actions, .empty-actions { display: flex; gap: 0.75rem; flex-wrap: wrap; justify-content: center; }
.sample-actions .add-piece-btn, .empty-actions .add-piece-btn { text-decoration: none; display: inline-flex; align-items: center; }
.sample-remove {
  padding: 0.75rem 1.4rem;
  border: 1px solid rgba(27, 45, 30, 0.3);
  border-radius: 999px;
  background: transparent;
  color: #1b2d1e;
  font: inherit;
  font-size: 0.78rem;
  font-weight: 600;
  letter-spacing: 0.12em;
  cursor: pointer;
}
.sample-remove:disabled { opacity: 0.6; cursor: default; }
.sample-badge { background: #1b2d1e !important; color: #e5c99b !important; }
@media (max-width: 760px) {
  .sample-banner { flex-direction: column; align-items: stretch; }
}
</style>

<!-- ==========================================================================
     TELEFON (până la 768px): antet compact, butoane în grilă, stil lucios.
     ========================================================================== -->
<style scoped>
@media (max-width: 768px) {
  .wardrobe-page {
    padding: 1.4rem 16px 2rem;
  }

  .eyebrow {
    font-size: 10px;
    letter-spacing: 0.22em;
  }

  .page-title {
    font-size: 40px;
    line-height: 1.05;
  }

  .page-subtitle {
    font-size: 15px;
    line-height: 1.55;
  }

  /* Cele patru butoane: două câte două, „Add garment” pe toată lățimea */
  .hero-actions {
    display: grid;
    grid-template-columns: 1fr 1fr;
    gap: 10px;
    width: 100%;
  }

  .hero-actions .stylist-cta-btn,
  .hero-actions .add-piece-btn {
    width: 100%;
    margin: 0;
    box-sizing: border-box;
    display: flex;
    align-items: center;
    justify-content: center;
    min-height: 48px;
    padding: 12px 8px;
    font-size: 10.5px;
    letter-spacing: 0.12em;
    text-align: center;
    border-radius: 14px;
  }

  .hero-actions .stylist-cta-btn {
    background: rgba(255, 251, 244, 0.62);
    border: 1px solid rgba(255, 255, 255, 0.7);
    box-shadow: 0 8px 22px -14px rgba(45, 30, 12, 0.45);
    backdrop-filter: blur(8px);
    -webkit-backdrop-filter: blur(8px);
  }

  .hero-actions .stylist-cta-btn:last-of-type {
    grid-column: 1 / -1;
  }

  .hero-actions .add-piece-btn {
    grid-column: 1 / -1;
    min-height: 54px;
    font-size: 12px;
    letter-spacing: 0.18em;
    border: 0;
    background: linear-gradient(180deg, #2e4b35, #1b2d1e);
    color: #f4eee4;
    box-shadow: 0 14px 28px -12px rgba(27, 45, 30, 0.7), inset 0 1px 0 rgba(255, 255, 255, 0.14);
  }

  /* Căutarea: pe o coloană, „flex: 1 1 320px” devenea o înălțime de 320px (spațiul gol de sub căutare) */
  .search-field {
    flex: none;
    max-width: none;
    width: 100%;
  }

  .search-field input {
    padding-top: 0.85rem;
    padding-bottom: 0.85rem;
    border-radius: 14px;
  }

  /* Sezon și sortare unul lângă altul */
  .toolbar-controls {
    display: grid;
    grid-template-columns: 1fr 1fr;
    gap: 10px;
  }

  .sort-field {
    flex-direction: column;
    align-items: stretch;
    gap: 6px;
    font-size: 0.65rem;
  }

  .sort-field select {
    width: 100%;
    border-radius: 12px;
    padding: 0.75rem 0.8rem;
  }
}

/* ---------- Iconița / poza piesei și scanarea cu AI (nou) ---------- */
.card-visual {
  display: block;
  width: 100%;
  margin: -0.4rem 0 1.1rem;
  padding: 0;
  border: 0;
  background: none;
  cursor: pointer;
  border-radius: 10px;
}
.card-visual :deep(.tile) { border-radius: 10px; transition: transform 0.35s ease; }
.garment-card:hover .card-visual :deep(.tile) { transform: scale(1.015); }

.scan-cta {
  border-color: #a9823f;
  color: #7a5a24;
  background-color: rgba(229, 201, 155, 0.25);
}
.scan-cta:hover { background-color: rgba(229, 201, 155, 0.45); }

.photo-panel {
  display: grid;
  grid-template-columns: 210px 1fr;
  gap: 1.4rem;
  align-items: center;
  margin-bottom: 1.4rem;
  padding-bottom: 1.4rem;
  border-bottom: 1px solid var(--border-subtle);
}
.photo-preview { position: relative; }
.photo-preview :deep(.tile) { border-radius: 12px; }
.scan-overlay {
  position: absolute;
  inset: 0;
  border-radius: 12px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 0.4rem;
  padding: 1rem;
  text-align: center;
  background: rgba(27, 45, 30, 0.7);
  color: #f3ead9;
  font-family: var(--font-sans);
  font-size: 0.72rem;
}
.scan-overlay strong { font-family: var(--font-serif); font-style: italic; font-weight: 400; font-size: 1.05rem; }
.scan-spinner {
  width: 26px;
  height: 26px;
  border-radius: 50%;
  border: 2.5px solid rgba(229, 201, 155, 0.3);
  border-top-color: #e5c99b;
  animation: scan-spin 0.8s linear infinite;
}
@keyframes scan-spin { to { transform: rotate(360deg); } }
.photo-side { display: flex; flex-direction: column; gap: 0.7rem; align-items: flex-start; }
.photo-text { margin: 0; font-family: var(--font-sans); font-size: 0.82rem; line-height: 1.5; color: var(--brown-muted); }
.scan-btn {
  background-color: var(--green-deep);
  color: #e5c99b;
  border: none;
  border-radius: 6px;
  padding: 0.85rem 1.5rem;
  font-family: var(--font-sans);
  font-size: 0.72rem;
  letter-spacing: 0.16em;
  cursor: pointer;
  transition: background-color 0.2s;
}
.scan-btn:hover:not(:disabled) { background-color: #263e2a; }
.scan-btn:disabled { opacity: 0.7; cursor: wait; }
.photo-btns { display: flex; gap: 0.6rem; flex-wrap: wrap; }
.remove-photo-btn { color: #9a3426; border-color: rgba(154, 52, 38, 0.3); }
.scan-note {
  margin: 0;
  padding: 0.55rem 0.8rem;
  border-radius: 6px;
  background: rgba(229, 201, 155, 0.3);
  border: 1px solid rgba(169, 130, 63, 0.35);
  font-family: var(--font-sans);
  font-size: 0.78rem;
  color: var(--green-deep);
}
</style>
