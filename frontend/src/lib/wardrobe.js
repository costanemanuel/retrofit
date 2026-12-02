/**
 * The exact option lists of the wardrobe form (the same as mobile/src/lib/wardrobe.ts),
 * so a piece added on the website looks identical in the mobile app and vice versa.
 */
export const CATEGORIES = [
    { value: 'Tops', label: 'Tops', icon: 'shirt' },
    { value: 'Tailoring', label: 'Tailoring', icon: 'blazer' },
    { value: 'Outerwear', label: 'Outerwear', icon: 'coat' },
    { value: 'Bottoms', label: 'Bottoms', icon: 'trousers' },
    { value: 'Activewear', label: 'Activewear & Lounge', icon: 'hoodie' },
    { value: 'Footwear', label: 'Footwear', icon: 'shoe' },
    { value: 'Accessories', label: 'Accessories', icon: 'watch' },
    { value: 'One-pieces', label: 'One-pieces', icon: 'onepiece' },
];
export const PALETTE = [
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
    { name: 'Black', hex: '#1A1A1A' },
];
export const FABRICS = [
    'Wool', 'Cashmere', 'Merino Wool', 'Cotton', 'Cotton-Elastane Blend', 'Heavyweight Cotton / Fleece',
    'French Terry', 'Polyester / Dry-Fit', 'Performance / Technical Knit', 'Linen', 'Tweed', 'Flannel',
    'Denim', 'Corduroy', 'Leather', 'Suede', 'Silk', 'Stainless Steel / Metal', 'Canvas',
];
export const PATTERNS = ['Solid', 'Pinstripe', 'Striped', 'Checked', 'Herringbone', 'Houndstooth', 'Floral'];
export const GARMENT_FITS = [
    'Slim', 'Regular', 'Relaxed', 'Loose', 'Oversized', 'Boxy', 'Straight', 'Wide Leg', 'Barrel', 'Balloon', 'Skinny', 'Tapered',
].map((f) => `${f} Fit`);
export const FOOTWEAR_STYLES = [
    'Penny Loafers', 'Tassel Loafers', 'Horsebit Loafers', 'Oxford / Dress Shoes', 'Derby / Brogues', 'Chelsea Boots',
    'Chukka / Desert Boots', 'Minimalist Leather Sneakers', 'Retro / Athletic Sneakers', 'Running / Gym Trainers',
];
export const ACCESSORY_TYPES = [
    'Dress Watch (Strap)', 'Classic Watch (Bracelet)', 'Sport / Smartwatch', 'Classic Belt', 'Braided / Casual Belt', 'Gloves',
    'Driving Gloves', 'Necktie / Bowtie', 'Pocket Square', 'Scarf / Winter Muffler', 'Classic Sunglasses',
    'Briefcase / Weekender Bag', 'Cardholder / Wallet', 'Hat / Flat Cap',
];
export const SEASONS = ['Spring', 'Summer', 'Autumn', 'Winter'];
export const ALL_SEASON = 'All-Season';
/** Footwear and accessories use a "style/type" list instead of a garment fit. */
export function fitOptionsFor(category) {
    if (category === 'Footwear')
        return { label: 'Style', options: FOOTWEAR_STYLES };
    if (category === 'Accessories')
        return { label: 'Type', options: ACCESSORY_TYPES };
    return { label: 'Fit', options: GARMENT_FITS };
}
export function categoryLabel(value) {
    return CATEGORIES.find((c) => c.value === value)?.label ?? value ?? '';
}
export function parseColors(value) {
    if (!value)
        return [];
    return value
        .split(' + ')
        .map((part) => {
        const m = part.trim().match(/^(.*)\s\((#[0-9A-Fa-f]{3,8})\)$/);
        if (m)
            return { name: m[1].trim(), hex: m[2] };
        const known = PALETTE.find((p) => p.name.toLowerCase() === part.trim().toLowerCase());
        return known ?? { name: part.trim(), hex: '#BFB3A0' };
    })
        .filter((s) => s.name);
}
export function formatColors(swatches) {
    return swatches.map((s) => `${s.name} (${s.hex})`).join(' + ');
}
/* ---------- seasons are stored as "All-Season" or "Autumn, Winter" ---------- */
export function parseSeasons(value) {
    if (!value || value === ALL_SEASON)
        return [];
    return value.split(',').map((s) => s.trim()).filter(Boolean);
}
export function formatSeasons(selected) {
    if (selected.length === 0 || selected.length === SEASONS.length)
        return ALL_SEASON;
    return SEASONS.filter((s) => selected.includes(s)).join(', ');
}
export function matchesSeason(item, season) {
    if (!season)
        return true;
    const value = item.season || ALL_SEASON;
    return value === ALL_SEASON || parseSeasons(value).includes(season);
}
/* ---------- helpers to read an item (effective* = value inherited from the catalogue garment) ---------- */
export const itemName = (i) => i.effectiveName || i.customName || 'Untitled piece';
export const itemCategory = (i) => i.effectiveCategory || i.category || '';
export const itemColor = (i) => i.effectiveColor || i.color || '';
export const itemFabric = (i) => i.effectiveFabric || i.fabric || '';
export const itemPattern = (i) => i.effectivePattern || i.pattern || '';
/**
 * Short line that tells two similar pieces apart, e.g. "Slim · Denim" vs "Wide Leg · Denim".
 * Name + color alone are not enough when you own two white jeans.
 */
export function itemDetails(i) {
    const pattern = itemPattern(i);
    return [i.fit?.replace(/ Fit$/, ''), itemFabric(i), pattern && pattern !== 'Solid' ? pattern : '']
        .filter(Boolean)
        .join(' · ');
}
export const DEFAULT_FORM = {
    customName: '',
    category: 'Bottoms',
    color: 'Cream (#F3EAD9)',
    fabric: 'Wool',
    pattern: 'Solid',
    fit: 'Relaxed Fit',
    season: ALL_SEASON,
    notes: '',
    garmentId: null,
    price: '',
};
export function itemToForm(i) {
    return {
        customName: i.customName || i.effectiveName || '',
        category: i.category || i.effectiveCategory || DEFAULT_FORM.category,
        color: i.color || i.effectiveColor || DEFAULT_FORM.color,
        fabric: i.fabric || i.effectiveFabric || DEFAULT_FORM.fabric,
        pattern: i.pattern || i.effectivePattern || DEFAULT_FORM.pattern,
        fit: i.fit || DEFAULT_FORM.fit,
        season: i.season || ALL_SEASON,
        notes: i.notes || '',
        garmentId: i.garmentId ?? null,
        price: i.price ?? '',
    };
}
/* ---------- which drawing to show for a piece ---------- */
const ACCESSORY_ICONS = [
    [/watch/i, 'watch'],
    [/belt/i, 'belt'],
    [/glove/i, 'glove'],
    [/tie|bowtie/i, 'tie'],
    [/pocket square/i, 'pocketsquare'],
    [/scarf|muffler/i, 'scarf'],
    [/sunglass|glasses/i, 'sunglasses'],
    [/wallet|cardholder/i, 'wallet'],
    [/hat|cap\b|fedora|beanie/i, 'hat'],
    [/bag|briefcase|weekender|tote/i, 'bag'],
];
/** Picks the icon from the category, then refines it using the style/type and the name. */
export function garmentIcon(category, fit, name) {
    const text = `${fit ?? ''} ${name ?? ''}`;
    switch (category) {
        case 'Tops':
            return 'shirt';
        case 'Tailoring':
            return 'blazer';
        case 'Outerwear':
            return 'coat';
        case 'Bottoms':
            return 'trousers';
        case 'Activewear':
            return 'hoodie';
        case 'One-pieces':
            return 'onepiece';
        case 'Footwear':
            if (/sneaker|trainer|running/i.test(text))
                return 'sneaker';
            if (/boot/i.test(text))
                return 'boot';
            return 'shoe';
        case 'Accessories':
            return ACCESSORY_ICONS.find(([re]) => re.test(text))?.[1] ?? 'bag';
        default:
            return ACCESSORY_ICONS.find(([re]) => re.test(text))?.[1] ?? 'hanger';
    }
}
export const itemIcon = (i) => garmentIcon(itemCategory(i), i.fit, itemName(i));
/** Turns the AI scan into the form's values (colors get their hex from our palette). */
export function scanToForm(scan) {
    const swatches = scan.colors
        .map((name) => PALETTE.find((p) => p.name === name))
        .filter((p) => !!p);
    return {
        ...DEFAULT_FORM,
        customName: scan.name,
        category: scan.category,
        color: formatColors(swatches.length ? swatches : [PALETTE[0]]),
        fabric: scan.fabric,
        pattern: scan.pattern,
        fit: scan.fit,
        season: formatSeasons(scan.seasons),
        notes: scan.notes,
    };
}

/** O piesă găsită de „several pieces in one photo” (backend: QuickPiece) → formularul unei piese. */
export function quickToForm(piece) {
    return {
        ...DEFAULT_FORM,
        customName: piece.name,
        category: piece.category,
        color: piece.color,
        fabric: piece.fabric,
        pattern: piece.pattern,
        fit: piece.fit,
        season: piece.season || ALL_SEASON,
        notes: '',
    };
}

/** Prețul din formular (text) → număr sau null (gol / invalid = fără preț). */
export function parsePrice(value) {
    const n = Number(String(value ?? '').replace(',', '.').trim());
    return String(value ?? '').trim() !== '' && Number.isFinite(n) && n >= 0 ? n : null;
}

/** „12 new outfits” sau, când numărătoarea ajunge la limită (999), „Hundreds of new outfits” (999+ părea inventat). */
export function outfitsText(n, word = 'new outfit') {
  if (n >= 999) return `Hundreds of ${word}s`;
  return `${n} ${word}${n === 1 ? '' : 's'}`;
}
