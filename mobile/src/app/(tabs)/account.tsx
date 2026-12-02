import { useFocusEffect } from 'expo-router';
import { useCallback, useState } from 'react';
import { Alert, ScrollView, StyleSheet, Text, View } from 'react-native';
import { useSafeAreaInsets } from 'react-native-safe-area-context';

import { GreenCard, Kicker } from '../../components/glossy';
import { Icon } from '../../components/Icon';
import { Card, Eyebrow, LinkRow, StatusBarShield, Title } from '../../components/ui';
import { API_BASE } from '../../config';
import { outfitsApi, wardrobeApi } from '../../lib/api';
import { useAuth } from '../../lib/auth';
import { CATEGORIES, itemCategory } from '../../lib/wardrobe';
import { colors, fonts, space, tabSpace } from '../../theme';

/** Profile, a quick summary of the wardrobe, and sign out. */
export default function AccountScreen() {
  const insets = useSafeAreaInsets();
  const { user, logout } = useAuth();
  const [counts, setCounts] = useState<Record<string, number>>({});
  const [total, setTotal] = useState<number | null>(null);
  const [outfits, setOutfits] = useState<number | null>(null);

  // Three requests in parallel each time the tab opens; each one may fail on its own without breaking the page.
  useFocusEffect(
    useCallback(() => {
      wardrobeApi
        .list()
        .then((items) => {
          const next: Record<string, number> = {};
          for (const i of items) next[itemCategory(i)] = (next[itemCategory(i)] ?? 0) + 1;
          setCounts(next);
          setTotal(items.length);
        })
        .catch(() => setTotal(null));
      outfitsApi.list().then((o) => setOutfits(o.length)).catch(() => setOutfits(null));
    }, []),
  );

  if (!user) return null;

  const initials = (user.username || user.email)
    .split(/\s+/)
    .map((p) => p[0])
    .join('')
    .slice(0, 2)
    .toUpperCase();
  const signInMethod =
    user.googleLinked && user.hasPassword !== false ? 'Google + password' : user.googleLinked ? 'Google' : 'Email & password';
  const max = Math.max(1, ...Object.values(counts));

  return (
    <View style={{ flex: 1 }}>
      <StatusBarShield />
      <ScrollView contentContainerStyle={{ paddingTop: insets.top + 14, paddingHorizontal: space.screen, paddingBottom: tabSpace(insets.bottom), gap: 18 }}>
        <View style={{ gap: 2 }}>
          <Eyebrow>Account</Eyebrow>
          <Title>Your atelier</Title>
        </View>

        <GreenCard>
          <View style={styles.profile}>
            <View style={styles.avatar}>
              <Text style={styles.avatarText}>{initials}</Text>
            </View>
            <View style={{ flex: 1, gap: 2 }}>
              <Kicker light>{user.role === 'ADMIN' ? 'Atelier admin' : 'Member'}</Kicker>
              <Text style={styles.name}>{user.username}</Text>
              <Text style={styles.email}>{user.email}</Text>
            </View>
          </View>
        </GreenCard>

        <View style={styles.stats}>
          <Stat value={total} label="Pieces" />
          <Stat value={outfits} label="Outfits logged" />
          <Stat value={Object.keys(counts).length || null} label="Categories" />
        </View>

        {total ? (
          <Card style={{ gap: 12 }}>
            <Eyebrow>By category</Eyebrow>
            {CATEGORIES.filter((c) => counts[c.value]).map((c) => (
              <View key={c.value} style={styles.barRow}>
                <Icon name={c.icon} size={18} color={colors.ink} />
                <Text style={styles.barLabel} numberOfLines={1}>
                  {c.label}
                </Text>
                <View style={styles.barTrack}>
                  <View style={[styles.barFill, { width: `${(counts[c.value] / max) * 100}%` }]} />
                </View>
                <Text style={styles.barValue}>{counts[c.value]}</Text>
              </View>
            ))}
          </Card>
        ) : null}

        <View style={{ gap: 10 }}>
          <LinkRow icon="user" label="Sign-in method" value={signInMethod} />
          <LinkRow icon="check" label="Role" value={user.role} />
          {user.createdAt && <LinkRow icon="calendar" label="Member since" value={new Date(user.createdAt).toLocaleDateString()} />}
          <LinkRow
            icon="logout"
            label="Sign out"
            danger
            onPress={() =>
              Alert.alert('Sign out?', 'You will need to sign in again on this phone.', [
                { text: 'Cancel', style: 'cancel' },
                { text: 'Sign out', style: 'destructive', onPress: () => void logout() },
              ])
            }
          />
        </View>

        <Text style={styles.server}>Connected to {API_BASE}</Text>
      </ScrollView>
    </View>
  );
}

function Stat({ value, label }: { value: number | null; label: string }) {
  return (
    <View style={styles.stat}>
      <Text style={styles.statValue}>{value ?? '—'}</Text>
      <Text style={styles.statLabel}>{label}</Text>
    </View>
  );
}

const styles = StyleSheet.create({
  profile: { flexDirection: 'row', alignItems: 'center', gap: 14 },
  avatar: {
    width: 62,
    height: 62,
    borderRadius: 31,
    borderWidth: 1.5,
    borderColor: colors.goldLight,
    backgroundColor: 'rgba(229,201,155,0.12)',
    alignItems: 'center',
    justifyContent: 'center',
  },
  avatarText: { fontFamily: fonts.serifItalic, fontSize: 22, color: colors.gold },
  name: { fontFamily: fonts.serifBoldItalic, fontSize: 22, color: '#FFF8EC' },
  email: { fontFamily: fonts.sans, fontSize: 13.5, color: 'rgba(244,238,228,0.7)' },
  stats: { flexDirection: 'row', gap: 10 },
  stat: {
    flex: 1,
    backgroundColor: 'rgba(251,248,243,0.82)',
    borderRadius: 18,
    borderWidth: 1,
    borderColor: 'rgba(255,255,255,0.75)',
    paddingVertical: 14,
    paddingHorizontal: 12,
    gap: 2,
  },
  statValue: { fontFamily: fonts.serifItalic, fontSize: 26, color: colors.ink },
  statLabel: { fontFamily: fonts.sans, fontSize: 12, color: colors.muted },
  barRow: { flexDirection: 'row', alignItems: 'center', gap: 10 },
  barLabel: { width: 108, fontFamily: fonts.sans, fontSize: 13.5, color: colors.text },
  barTrack: { flex: 1, height: 6, borderRadius: 3, backgroundColor: 'rgba(27,45,30,0.08)', overflow: 'hidden' },
  barFill: { height: 6, borderRadius: 3, backgroundColor: colors.ink },
  barValue: { width: 26, textAlign: 'right', fontFamily: fonts.sansSemi, fontSize: 13, color: colors.text },
  server: { fontFamily: fonts.sans, fontSize: 11.5, color: colors.muted, textAlign: 'center', marginTop: 4 },
});
