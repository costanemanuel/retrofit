/**
 * Design tokens. Same brand as the website (cream, deep green, gold, Playfair + Inter),
 * but lighter and calmer for a small screen: one background, white-ish cards, very soft lines.
 */
export const colors = {
  bg: '#F4EEE4',
  surface: '#FBF8F3',
  surfaceAlt: '#EDE5D8',
  ink: '#1B2D1E', // deep green — titles, primary buttons
  text: '#4A4033', // warm brown — body text
  muted: '#968A7A',
  line: 'rgba(27, 45, 30, 0.09)',
  lineStrong: 'rgba(27, 45, 30, 0.18)',
  gold: '#D8B87C',
  goldLight: '#E5C99B', // the website's gold accent on dark green
  inkTop: '#2E4B35', // lighter green for glossy gradients
  onInk: '#F4EEE4', // text on green
  danger: '#9A3426',
  white: '#FFFFFF',
};

export const fonts = {
  serif: 'PlayfairDisplay_600SemiBold',
  serifItalic: 'PlayfairDisplay_400Regular_Italic',
  serifBoldItalic: 'PlayfairDisplay_600SemiBold_Italic',
  sans: 'Inter_400Regular',
  sansMedium: 'Inter_500Medium',
  sansSemi: 'Inter_600SemiBold',
};

export const radius = { sm: 10, md: 14, lg: 20, xl: 28, pill: 999 };

export const space = { screen: 20 };

/** Very soft shadow used for cards and floating buttons. */
export const shadow = {
  shadowColor: '#3A2E1C',
  shadowOpacity: 0.08,
  shadowRadius: 14,
  shadowOffset: { width: 0, height: 6 },
  elevation: 2,
};

/** Space to leave at the bottom of tab screens so content isn't hidden by the floating tab bar. */
export const TAB_BAR_HEIGHT = 64;
export const tabSpace = (bottomInset: number) => TAB_BAR_HEIGHT + Math.max(bottomInset, 10) + 28;
