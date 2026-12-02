import { LinearGradient } from 'expo-linear-gradient';
import type { ReactNode } from 'react';
import { Pressable, StyleSheet, Text, View, type StyleProp, type ViewStyle } from 'react-native';

import { colors, fonts } from '../theme';
import { Icon, type IconName } from './Icon';

/**
 * The website's "glossy" look, as reusable pieces:
 *  - GreenCard: deep-green card with a soft gradient and a thin light edge on top (like polished lacquer)
 *  - GlassCard: frosted cream panel with a white edge, for content laid over pictures
 *  - GoldButton: the gold call-to-action used on dark green
 *  - Segmented: the pill switcher (e.g. Rules / Colors / Tips)
 */

export function GreenCard({ children, style }: { children: ReactNode; style?: StyleProp<ViewStyle> }) {
  return (
    <View style={[styles.greenShadow, style]}>
      <LinearGradient
        colors={[colors.inkTop, colors.ink, '#132119']}
        locations={[0, 0.6, 1]}
        start={{ x: 0, y: 0 }}
        end={{ x: 1, y: 1 }}
        style={styles.green}
      >
        {children}
      </LinearGradient>
    </View>
  );
}

export function GlassCard({ children, style }: { children: ReactNode; style?: StyleProp<ViewStyle> }) {
  return <View style={[styles.glass, style]}>{children}</View>;
}

export function GoldButton({
  title,
  onPress,
  icon,
  style,
}: {
  title: string;
  onPress: () => void;
  icon?: IconName;
  style?: StyleProp<ViewStyle>;
}) {
  return (
    <Pressable onPress={onPress} style={({ pressed }) => [styles.gold, pressed && { opacity: 0.85 }, style]}>
      {icon && <Icon name={icon} size={17} color={colors.ink} />}
      <Text style={styles.goldText}>{title}</Text>
    </Pressable>
  );
}

/** Uppercase, widely spaced label — the website's "eyebrow" text. */
export function Kicker({ children, light }: { children: ReactNode; light?: boolean }) {
  return <Text style={[styles.kicker, light && { color: colors.goldLight }]}>{children}</Text>;
}

/** Thin line with a centered label, like "THE WELL-DRESSED MAN" on the website. */
export function Divider({ label }: { label: string }) {
  return (
    <View style={styles.dividerRow}>
      <View style={styles.dividerLine} />
      <Text style={styles.dividerText}>{label}</Text>
      <View style={styles.dividerLine} />
    </View>
  );
}

export function Segmented<T extends string>({
  options,
  value,
  onChange,
}: {
  options: { value: T; label: string }[];
  value: T;
  onChange: (v: T) => void;
}) {
  return (
    <View style={styles.segment}>
      {options.map((o) => {
        const active = o.value === value;
        return (
          <Pressable key={o.value} onPress={() => onChange(o.value)} style={[styles.segmentItem, active && styles.segmentActive]}>
            <Text style={[styles.segmentText, active && styles.segmentTextActive]}>{o.label}</Text>
          </Pressable>
        );
      })}
    </View>
  );
}

const styles = StyleSheet.create({
  greenShadow: {
    borderRadius: 24,
    shadowColor: '#132119',
    shadowOpacity: 0.35,
    shadowRadius: 18,
    shadowOffset: { width: 0, height: 12 },
    elevation: 8,
  },
  green: {
    borderRadius: 24,
    padding: 22,
    borderTopWidth: 1,
    borderTopColor: 'rgba(255,255,255,0.14)',
    overflow: 'hidden',
  },
  glass: {
    borderRadius: 22,
    padding: 18,
    backgroundColor: 'rgba(251, 248, 243, 0.9)',
    borderWidth: 1,
    borderColor: 'rgba(255, 255, 255, 0.75)',
    shadowColor: '#3A2E1C',
    shadowOpacity: 0.1,
    shadowRadius: 16,
    shadowOffset: { width: 0, height: 8 },
    // No Android elevation: on a see-through card it draws a grey box inside the card.
  },
  gold: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'center',
    gap: 8,
    height: 48,
    paddingHorizontal: 22,
    borderRadius: 999,
    backgroundColor: colors.goldLight,
  },
  goldText: { fontFamily: fonts.sansSemi, fontSize: 12.5, letterSpacing: 1.8, color: colors.ink, textTransform: 'uppercase' },
  kicker: { fontFamily: fonts.sansMedium, fontSize: 10.5, letterSpacing: 2.6, color: '#7A6048', textTransform: 'uppercase' },
  dividerRow: { flexDirection: 'row', alignItems: 'center', gap: 12 },
  dividerLine: { flex: 1, height: 1, backgroundColor: 'rgba(69,58,38,0.25)' },
  dividerText: { fontFamily: fonts.sansMedium, fontSize: 10.5, letterSpacing: 2.4, color: colors.text },
  segment: {
    flexDirection: 'row',
    padding: 4,
    borderRadius: 999,
    backgroundColor: 'rgba(251,248,243,0.75)',
    borderWidth: 1,
    borderColor: 'rgba(255,255,255,0.75)',
  },
  segmentItem: { flex: 1, height: 38, borderRadius: 999, alignItems: 'center', justifyContent: 'center' },
  segmentActive: { backgroundColor: colors.ink },
  segmentText: { fontFamily: fonts.sansMedium, fontSize: 13, color: colors.text },
  segmentTextActive: { color: colors.goldLight },
});
