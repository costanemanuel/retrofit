/** Small color helpers used to tint each garment tile with the garment's own color. */

function toRgb(hex: string) {
  let h = hex.replace('#', '');
  if (h.length === 3) h = h.split('').map((c) => c + c).join('');
  const n = parseInt(h.slice(0, 6), 16);
  if (Number.isNaN(n)) return { r: 191, g: 179, b: 160 };
  return { r: (n >> 16) & 255, g: (n >> 8) & 255, b: n & 255 };
}

function toHex({ r, g, b }: { r: number; g: number; b: number }) {
  return '#' + [r, g, b].map((v) => Math.round(Math.max(0, Math.min(255, v))).toString(16).padStart(2, '0')).join('');
}

/** Blend two colors: amount 0 = a, 1 = b. */
export function mix(a: string, b: string, amount: number) {
  const x = toRgb(a);
  const y = toRgb(b);
  return toHex({ r: x.r + (y.r - x.r) * amount, g: x.g + (y.g - x.g) * amount, b: x.b + (y.b - x.b) * amount });
}

/** Perceived brightness, 0 (black) … 1 (white). */
export function luminance(hex: string) {
  const { r, g, b } = toRgb(hex);
  return (0.299 * r + 0.587 * g + 0.114 * b) / 255;
}

/** Background + icon colors for a garment tile, readable for both light and dark garments. */
export function tileColors(hex: string) {
  const light = luminance(hex) > 0.62;
  return {
    background: light ? mix(hex, '#E9E0D1', 0.35) : mix(hex, '#FBF8F3', 0.8),
    icon: light ? mix(hex, '#1B1712', 0.62) : hex,
  };
}
