import { BlurView } from 'expo-blur';
import { Image } from 'expo-image';
import { LinearGradient } from 'expo-linear-gradient';
import { useState, type ReactNode, type Ref } from 'react';
import {
  ActivityIndicator,
  KeyboardAvoidingView,
  Pressable,
  ScrollView,
  StyleSheet,
  Text,
  TextInput,
  useWindowDimensions,
  View,
  type TextInputProps,
} from 'react-native';
import Animated, { FadeIn, FadeInDown } from 'react-native-reanimated';
import { useSafeAreaInsets } from 'react-native-safe-area-context';

import { colors, fonts } from '../theme';

/**
 * Sign in / Register frame — the phone version of the website's sign-in page:
 * the two gentlemen of the atelier facing each other at the top, and a frosted-glass panel
 * rising over the bottom of the illustration. Same words, same fonts, same colors as the website.
 *
 * The illustration is one 1080 px image made from the website's picture (both figures, cropped
 * and blended for a portrait screen), loaded with expo-image, which decodes and caches it efficiently.
 */

const HERO = require('../../assets/images/auth-hero.jpg');
const HERO_RATIO = 1184 / 1080; // height / width of the image file

export function AuthShell({
  eyebrow,
  title,
  subtitle,
  children,
  footer,
}: {
  eyebrow: string;
  title: string;
  subtitle: string;
  children: ReactNode;
  footer?: ReactNode;
}) {
  const insets = useSafeAreaInsets();
  const { width } = useWindowDimensions();
  const heroHeight = Math.round(width * HERO_RATIO);

  return (
    <KeyboardAvoidingView style={styles.root} behavior="padding">
      <ScrollView
        bounces={false}
        keyboardShouldPersistTaps="handled"
        showsVerticalScrollIndicator={false}
        contentContainerStyle={{ paddingBottom: insets.bottom + 28 }}
      >
        {/* Illustration */}
        <Animated.View entering={FadeIn.duration(600)} style={[styles.hero, { height: heroHeight }]}>
          <Image source={HERO} style={{ width, height: heroHeight }} contentFit="cover" transition={250} />
          <LinearGradient
            colors={['rgba(244,238,228,0.92)', 'rgba(244,238,228,0)']}
            style={[styles.fadeTop, { height: insets.top + 90 }]}
          />
          <LinearGradient
            colors={['rgba(244,238,228,0)', 'rgba(244,238,228,0.75)', colors.bg]}
            locations={[0, 0.55, 1]}
            style={styles.fadeBottom}
          />
          <View style={[styles.brand, { top: insets.top + 8 }]}>
            <Text style={styles.brandName}>RetroFit</Text>
            <Text style={styles.brandTag}>SARTORIAL & VINTAGE</Text>
          </View>
        </Animated.View>

        {/* Glass panel */}
        <Animated.View entering={FadeInDown.delay(150).duration(550)} style={styles.panelWrap}>
          <View style={styles.panel}>
            <BlurView intensity={40} tint="light" style={StyleSheet.absoluteFill} />
            <View style={styles.panelInner}>
              <Text style={styles.eyebrow}>{eyebrow}</Text>
              <Text style={styles.title}>{title}</Text>
              <Text style={styles.subtitle}>{subtitle}</Text>
              <View style={{ gap: 20, marginTop: 26, alignSelf: 'stretch' }}>{children}</View>
            </View>
          </View>
          {footer && <View style={{ marginTop: 22 }}>{footer}</View>}
        </Animated.View>
      </ScrollView>
    </KeyboardAvoidingView>
  );
}

/** Underlined input with an uppercase label — the website's form style. */
export function AuthField({ label, ...props }: TextInputProps & { label: string; ref?: Ref<TextInput> }) {
  const [focused, setFocused] = useState(false);
  return (
    <View style={{ gap: 4 }}>
      <Text style={[styles.label, focused && { color: colors.ink }]}>{label}</Text>
      <TextInput
        placeholderTextColor="rgba(74,64,51,0.35)"
        {...props}
        onFocus={(e) => {
          setFocused(true);
          props.onFocus?.(e);
        }}
        onBlur={(e) => {
          setFocused(false);
          props.onBlur?.(e);
        }}
        style={[styles.input, focused && styles.inputFocused]}
      />
    </View>
  );
}

/** Deep-green button with a soft gradient and letter-spaced caps, like the website. */
export function AuthButton({ title, onPress, loading }: { title: string; onPress: () => void; loading?: boolean }) {
  return (
    <Pressable
      onPress={onPress}
      disabled={loading}
      style={({ pressed }) => [styles.buttonShadow, pressed && { transform: [{ scale: 0.985 }], opacity: 0.92 }]}
    >
      <LinearGradient colors={['#2E4733', colors.ink]} style={styles.button}>
        {loading ? <ActivityIndicator color={colors.gold} /> : <Text style={styles.buttonText}>{title}</Text>}
      </LinearGradient>
    </Pressable>
  );
}

export function AuthError({ children }: { children?: string | null }) {
  if (!children) return null;
  return (
    <View style={styles.errorBox}>
      <Text style={styles.errorText}>{children}</Text>
    </View>
  );
}

const styles = StyleSheet.create({
  root: { flex: 1, backgroundColor: colors.bg },
  hero: { overflow: 'hidden' },
  fadeTop: { position: 'absolute', top: 0, left: 0, right: 0 },
  fadeBottom: { position: 'absolute', left: 0, right: 0, bottom: 0, height: '38%' },
  brand: { position: 'absolute', left: 0, right: 0, alignItems: 'center' },
  brandName: { fontFamily: fonts.serif, fontSize: 26, color: colors.ink, letterSpacing: 0.3 },
  brandTag: { fontFamily: fonts.sansMedium, fontSize: 9.5, letterSpacing: 2.4, color: colors.text, marginTop: -2 },

  panelWrap: { marginTop: -118, paddingHorizontal: 18 },
  panel: {
    borderRadius: 30,
    overflow: 'hidden',
    borderWidth: 1,
    borderColor: 'rgba(255,255,255,0.7)',
    backgroundColor: 'rgba(250,246,238,0.8)',
  },
  panelInner: { paddingHorizontal: 26, paddingTop: 30, paddingBottom: 28, alignItems: 'center' },
  eyebrow: { fontFamily: fonts.sansMedium, fontSize: 11, letterSpacing: 3.2, color: colors.text },
  title: { fontFamily: fonts.serifBoldItalic, fontSize: 40, lineHeight: 50, color: colors.ink, marginTop: 6 },
  subtitle: { fontFamily: fonts.sans, fontSize: 15, lineHeight: 22, color: colors.text, textAlign: 'center', marginTop: 4 },

  label: { fontFamily: fonts.sansMedium, fontSize: 11, letterSpacing: 2.2, color: colors.muted },
  input: {
    fontFamily: fonts.sans,
    fontSize: 16,
    color: colors.ink,
    paddingVertical: 10,
    paddingHorizontal: 0,
    borderBottomWidth: 1,
    borderBottomColor: 'rgba(27,45,30,0.22)',
  },
  inputFocused: { borderBottomColor: colors.ink, borderBottomWidth: 1.5 },

  buttonShadow: {
    borderRadius: 16,
    shadowColor: '#1B2D1E',
    shadowOpacity: 0.28,
    shadowRadius: 14,
    shadowOffset: { width: 0, height: 8 },
    elevation: 5,
    marginTop: 6,
  },
  button: { height: 56, borderRadius: 16, alignItems: 'center', justifyContent: 'center' },
  buttonText: { fontFamily: fonts.sansSemi, fontSize: 14, letterSpacing: 3, color: colors.onInk, textTransform: 'uppercase' },

  errorBox: {
    borderLeftWidth: 3,
    borderLeftColor: colors.danger,
    backgroundColor: 'rgba(154,52,38,0.08)',
    borderRadius: 10,
    paddingVertical: 12,
    paddingHorizontal: 14,
  },
  errorText: { fontFamily: fonts.sansMedium, fontSize: 14, color: colors.danger, lineHeight: 20 },
});
