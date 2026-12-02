import { useState, type ReactNode } from 'react';
import {
  ActivityIndicator,
  Pressable,
  StyleSheet,
  Text,
  TextInput,
  View,
  type StyleProp,
  type TextInputProps,
  type ViewStyle,
} from 'react-native';
import { useSafeAreaInsets } from 'react-native-safe-area-context';

import { colors, fonts, radius, shadow } from '../theme';
import { Icon, type IconName } from './Icon';

/** Small reusable building blocks, so every screen shares one look. */

export function Eyebrow({ children, color }: { children: ReactNode; color?: string }) {
  return <Text style={[styles.eyebrow, color ? { color } : null]}>{children}</Text>;
}

export function Title({ children, size = 30 }: { children: ReactNode; size?: number }) {
  return <Text style={[styles.title, { fontSize: size, lineHeight: size * 1.2 }]}>{children}</Text>;
}

/** Opaque strip under the phone's status bar, so scrolled content never runs under the clock. */
export function StatusBarShield() {
  const insets = useSafeAreaInsets();
  return <View pointerEvents="none" style={[styles.shield, { height: insets.top }]} />;
}

type FieldProps = TextInputProps & { label?: string; icon?: IconName; right?: ReactNode };

export function Field({ label, icon, right, style, ...props }: FieldProps) {
  const [focused, setFocused] = useState(false);
  return (
    <View style={{ gap: 8 }}>
      {label && <Eyebrow>{label}</Eyebrow>}
      <View style={[styles.inputWrap, focused && styles.inputWrapFocused, props.multiline && { alignItems: 'flex-start' }]}>
        {icon && <Icon name={icon} size={18} color={colors.muted} style={{ marginLeft: 14 }} />}
        <TextInput
          placeholderTextColor="rgba(74,64,51,0.38)"
          {...props}
          onFocus={(e) => {
            setFocused(true);
            props.onFocus?.(e);
          }}
          onBlur={(e) => {
            setFocused(false);
            props.onBlur?.(e);
          }}
          style={[styles.input, props.multiline && styles.inputMultiline, style]}
        />
        {right}
      </View>
    </View>
  );
}

type ButtonProps = {
  title: string;
  onPress: () => void;
  variant?: 'primary' | 'secondary' | 'danger';
  icon?: IconName;
  loading?: boolean;
  disabled?: boolean;
  style?: StyleProp<ViewStyle>;
};

export function Button({ title, onPress, variant = 'primary', icon, loading, disabled, style }: ButtonProps) {
  const primary = variant === 'primary';
  const fg = primary ? colors.onInk : variant === 'danger' ? colors.danger : colors.ink;
  return (
    <Pressable
      onPress={onPress}
      disabled={disabled || loading}
      style={({ pressed }) => [
        styles.button,
        primary ? styles.buttonPrimary : styles.buttonSecondary,
        variant === 'danger' && { borderColor: 'rgba(154,52,38,0.25)' },
        (pressed || disabled) && { opacity: 0.7 },
        style,
      ]}
    >
      {loading ? (
        <ActivityIndicator color={fg} />
      ) : (
        <>
          {icon && <Icon name={icon} size={18} color={fg} />}
          <Text style={[styles.buttonText, { color: fg }]}>{title}</Text>
        </>
      )}
    </Pressable>
  );
}

export function IconButton({
  name,
  onPress,
  filled,
  size = 42,
  badge,
  accessibilityLabel,
}: {
  name: IconName;
  onPress: () => void;
  filled?: boolean;
  size?: number;
  badge?: boolean;
  accessibilityLabel?: string;
}) {
  return (
    <Pressable
      onPress={onPress}
      hitSlop={6}
      accessibilityLabel={accessibilityLabel}
      style={({ pressed }) => [
        {
          width: size,
          height: size,
          borderRadius: size / 2,
          alignItems: 'center',
          justifyContent: 'center',
          backgroundColor: filled ? colors.ink : colors.surface,
          borderWidth: filled ? 0 : 1,
          borderColor: colors.line,
        },
        filled && shadow,
        pressed && { opacity: 0.7, transform: [{ scale: 0.96 }] },
      ]}
    >
      <Icon name={name} size={size * 0.48} color={filled ? colors.onInk : colors.ink} />
      {badge && <View style={styles.badgeDot} />}
    </Pressable>
  );
}

export function Chip({
  label,
  active,
  onPress,
  icon,
}: {
  label: string;
  active?: boolean;
  onPress: () => void;
  icon?: IconName;
}) {
  return (
    <Pressable
      onPress={onPress}
      hitSlop={4}
      style={({ pressed }) => [styles.chip, active && styles.chipActive, pressed && { opacity: 0.7 }]}
    >
      {icon && <Icon name={icon} size={16} color={active ? colors.onInk : colors.text} />}
      <Text style={[styles.chipText, active && styles.chipTextActive]}>{label}</Text>
    </Pressable>
  );
}

export function Swatch({ hex, size = 14 }: { hex: string; size?: number }) {
  return (
    <View
      style={{
        width: size,
        height: size,
        borderRadius: size / 2,
        backgroundColor: hex,
        borderWidth: 1,
        borderColor: 'rgba(0,0,0,0.12)',
      }}
    />
  );
}

export function ErrorText({ children }: { children?: string | null }) {
  if (!children) return null;
  return <Text style={styles.error}>{children}</Text>;
}

export function Card({ children, style }: { children: ReactNode; style?: StyleProp<ViewStyle> }) {
  return <View style={[styles.card, style]}>{children}</View>;
}

/** A tappable row with an icon, a label and an arrow (used in Account and on the piece screen). */
export function LinkRow({
  icon,
  label,
  value,
  onPress,
  danger,
}: {
  icon: IconName;
  label: string;
  value?: string;
  onPress?: () => void;
  danger?: boolean;
}) {
  const fg = danger ? colors.danger : colors.ink;
  return (
    <Pressable
      onPress={onPress}
      disabled={!onPress}
      style={({ pressed }) => [styles.linkRow, pressed && { opacity: 0.7 }]}
    >
      <Icon name={icon} size={20} color={fg} />
      <Text style={[styles.linkText, { color: fg }]}>{label}</Text>
      {value ? <Text style={styles.linkValue} numberOfLines={1}>{value}</Text> : null}
      {onPress && !danger ? <Icon name="chevron-right" size={18} color={colors.muted} /> : null}
    </Pressable>
  );
}

const styles = StyleSheet.create({
  eyebrow: {
    fontFamily: fonts.sansSemi,
    fontSize: 11,
    letterSpacing: 1.6,
    textTransform: 'uppercase',
    color: colors.muted,
  },
  title: { fontFamily: fonts.serifItalic, color: colors.ink, letterSpacing: -0.3 },
  shield: { position: 'absolute', top: 0, left: 0, right: 0, backgroundColor: colors.bg, zIndex: 10 },
  inputWrap: {
    flexDirection: 'row',
    alignItems: 'center',
    backgroundColor: colors.surface,
    borderWidth: 1,
    borderColor: colors.line,
    borderRadius: radius.md,
  },
  inputWrapFocused: { borderColor: colors.lineStrong, backgroundColor: colors.white },
  input: {
    flex: 1,
    fontFamily: fonts.sans,
    fontSize: 15,
    color: colors.text,
    paddingHorizontal: 14,
    paddingVertical: 13,
  },
  inputMultiline: { minHeight: 100, textAlignVertical: 'top' },
  button: {
    minHeight: 52,
    borderRadius: radius.pill,
    alignItems: 'center',
    justifyContent: 'center',
    flexDirection: 'row',
    gap: 8,
    paddingHorizontal: 22,
  },
  buttonPrimary: { backgroundColor: colors.ink },
  buttonSecondary: { borderWidth: 1, borderColor: colors.lineStrong, backgroundColor: 'transparent' },
  buttonText: { fontFamily: fonts.sansSemi, fontSize: 15, letterSpacing: 0.2 },
  badgeDot: {
    position: 'absolute',
    top: 8,
    right: 9,
    width: 7,
    height: 7,
    borderRadius: 4,
    backgroundColor: colors.gold,
  },
  chip: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 6,
    height: 36,
    paddingHorizontal: 14,
    borderRadius: radius.pill,
    borderWidth: 1,
    borderColor: colors.line,
    backgroundColor: colors.surface,
  },
  chipActive: { backgroundColor: colors.ink, borderColor: colors.ink },
  chipText: { fontFamily: fonts.sansMedium, fontSize: 13, color: colors.text },
  chipTextActive: { color: colors.onInk },
  error: { fontFamily: fonts.sansMedium, fontSize: 13, color: colors.danger, lineHeight: 19 },
  linkRow: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 12,
    paddingVertical: 15,
    paddingHorizontal: 16,
    borderRadius: radius.md,
    backgroundColor: colors.surface,
    borderWidth: 1,
    borderColor: colors.line,
  },
  linkText: { flex: 1, fontFamily: fonts.sansMedium, fontSize: 15 },
  linkValue: { fontFamily: fonts.sans, fontSize: 14, color: colors.muted, maxWidth: '55%' },
  card: {
    backgroundColor: colors.surface,
    borderRadius: radius.lg,
    borderWidth: 1,
    borderColor: colors.line,
    padding: 18,
  },
});
