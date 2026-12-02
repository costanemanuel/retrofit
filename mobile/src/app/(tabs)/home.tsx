import { Image } from 'expo-image';
import { LinearGradient } from 'expo-linear-gradient';
import { router, useFocusEffect } from 'expo-router';
import { useCallback, useState } from 'react';
import { Pressable, ScrollView, StyleSheet, Text, useWindowDimensions, View } from 'react-native';
import { useSafeAreaInsets } from 'react-native-safe-area-context';

import { Divider, GoldButton, GreenCard, Kicker } from '../../components/glossy';
import { Icon } from '../../components/Icon';
import { StatusBarShield } from '../../components/ui';
import { cachedWardrobe, outfitsApi, wardrobeApi } from '../../lib/api';
import { useAuth } from '../../lib/auth';
import { colors, fonts, space, tabSpace } from '../../theme';

/**
 * Home — the phone version of the website's Catalog page:
 * hero photo, "Elegance is never accidental.", a glossy summary of YOUR wardrobe,
 * the three pillars (The Fit / The Palette / The Details) and the AI stylist card.
 */

const PILLARS = [
  { title: 'THE FIT', image: require('../../../assets/photos/pillar-fit.jpg'), section: 'rules' },
  { title: 'THE PALETTE', image: require('../../../assets/photos/pillar-palette.jpg'), section: 'colors' },
  { title: 'THE DETAILS', image: require('../../../assets/photos/pillar-details.jpg'), section: 'tips' },
] as const;

function greeting() {
  const h = new Date().getHours();
  if (h < 12) return 'Good morning';
  if (h < 18) return 'Good afternoon';
  return 'Good evening';
}

export default function HomeScreen() {
  const insets = useSafeAreaInsets();
  const { width } = useWindowDimensions();
  const { user } = useAuth();
  const [pieces, setPieces] = useState<number | null>(() => cachedWardrobe()?.length ?? null);
  const [outfits, setOutfits] = useState<number | null>(null);

  useFocusEffect(
    useCallback(() => {
      wardrobeApi.list().then((l) => setPieces(l.length)).catch(() => {});
      outfitsApi.list().then((l) => setOutfits(l.length)).catch(() => {});
    }, []),
  );

  const firstName = (user?.username || '').split(/\s+/)[0];

  return (
    <View style={{ flex: 1 }}>
      <StatusBarShield />
      <ScrollView
        contentContainerStyle={{ paddingTop: insets.top + 12, paddingBottom: tabSpace(insets.bottom), gap: 26 }}
        showsVerticalScrollIndicator={false}
      >
        {/* Brand row */}
        <View style={styles.brandRow}>
          <Text style={styles.brand}>RetroFit</Text>
          <Text style={styles.brandTag}>SARTORIAL & VINTAGE</Text>
        </View>

        {/* Hero */}
        <View style={{ paddingHorizontal: space.screen, gap: 18 }}>
          <View style={[styles.hero, { height: width * 0.66 }]}>
            <Image source={require('../../../assets/photos/home-hero.jpg')} style={StyleSheet.absoluteFill} contentFit="cover" contentPosition="top" transition={250} />
            <LinearGradient colors={['transparent', 'rgba(19,33,24,0.55)']} style={StyleSheet.absoluteFill} />
            <Text style={styles.heroGreeting}>
              {greeting()}
              {firstName ? `, ${firstName}` : ''}
            </Text>
          </View>

          <View style={{ gap: 8 }}>
            <Kicker>The art of dressing well · Est. 1974</Kicker>
            <Text style={styles.title}>Elegance is never accidental.</Text>
            <Text style={styles.lead}>
              True style ignores fleeting trends. Master the art of enduring proportions and effortless combinations.
            </Text>
          </View>
        </View>

        {/* Your wardrobe at a glance */}
        <View style={{ paddingHorizontal: space.screen }}>
          <GreenCard>
            <Kicker light>Your private archive</Kicker>
            <View style={styles.statsRow}>
              <View style={{ flex: 1 }}>
                <Text style={styles.statValue}>{pieces ?? '—'}</Text>
                <Text style={styles.statLabel}>pieces catalogued</Text>
              </View>
              <View style={styles.statDivider} />
              <Pressable style={{ flex: 1 }} onPress={() => router.push('/journal')}>
                <Text style={styles.statValue}>{outfits ?? '—'}</Text>
                <Text style={styles.statLabel}>outfits in the journal ›</Text>
              </Pressable>
            </View>
            <GoldButton title="Open wardrobe" icon="hanger" onPress={() => router.navigate('/wardrobe')} />
          </GreenCard>
        </View>

        {/* Pillars */}
        <View style={{ paddingHorizontal: space.screen, gap: 18 }}>
          <Divider label="THE WELL-DRESSED MAN" />
          {PILLARS.map((p) => (
            <Pressable
              key={p.title}
              onPress={() => router.navigate({ pathname: '/guide', params: { section: p.section } })}
              style={({ pressed }) => [pressed && { opacity: 0.9, transform: [{ scale: 0.99 }] }]}
            >
              <View style={styles.pillar}>
                <Image source={p.image} style={StyleSheet.absoluteFill} contentFit="cover" contentPosition="top" transition={250} />
                <LinearGradient colors={['transparent', 'rgba(19,33,24,0.7)']} locations={[0.45, 1]} style={StyleSheet.absoluteFill} />
                <View style={styles.pillarLabel}>
                  <Text style={styles.pillarTitle}>{p.title}</Text>
                  <Icon name="arrow" size={18} color={colors.goldLight} />
                </View>
              </View>
            </Pressable>
          ))}
        </View>

        {/* AI stylist */}
        <View style={{ paddingHorizontal: space.screen }}>
          <GreenCard style={{ alignItems: 'center' }}>
            <View style={styles.advisorBadge}>
              <Icon name="sparkle" size={26} color={colors.goldLight} />
            </View>
            <Kicker light>Your private style advisor</Kicker>
            <Text style={styles.advisorText}>
              Personalized style guidance, curated looks and timeless recommendations — built from the clothes you own.
            </Text>
            <GoldButton title="Ask the stylist" onPress={() => router.navigate('/stylist')} style={{ alignSelf: 'stretch' }} />
          </GreenCard>
        </View>
      </ScrollView>
    </View>
  );
}

const styles = StyleSheet.create({
  brandRow: { flexDirection: 'row', alignItems: 'baseline', gap: 10, paddingHorizontal: space.screen },
  brand: { fontFamily: fonts.serif, fontSize: 26, color: colors.ink },
  brandTag: { fontFamily: fonts.sansMedium, fontSize: 9, letterSpacing: 2.2, color: colors.text },
  hero: { borderRadius: 24, overflow: 'hidden', justifyContent: 'flex-end', padding: 18, backgroundColor: colors.surfaceAlt },
  heroGreeting: { fontFamily: fonts.serifItalic, fontSize: 22, color: '#FFF8EC' },
  title: { fontFamily: fonts.serifBoldItalic, fontSize: 40, lineHeight: 46, color: colors.ink },
  lead: { fontFamily: fonts.sans, fontSize: 15, lineHeight: 23, color: colors.text },
  statsRow: { flexDirection: 'row', alignItems: 'center', marginTop: 14, marginBottom: 20 },
  statValue: { fontFamily: fonts.serifItalic, fontSize: 38, color: '#FFF8EC' },
  statLabel: { fontFamily: fonts.sans, fontSize: 12.5, color: 'rgba(244,238,228,0.7)' },
  statDivider: { width: 1, alignSelf: 'stretch', backgroundColor: 'rgba(229,201,155,0.25)', marginHorizontal: 18 },
  pillar: { height: 210, borderRadius: 22, overflow: 'hidden', justifyContent: 'flex-end', backgroundColor: colors.surfaceAlt },
  pillarLabel: { flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between', padding: 18 },
  pillarTitle: { fontFamily: fonts.sansSemi, fontSize: 13, letterSpacing: 3, color: '#FFF8EC' },
  advisorBadge: {
    width: 56,
    height: 56,
    borderRadius: 28,
    borderWidth: 1,
    borderColor: 'rgba(229,201,155,0.45)',
    alignItems: 'center',
    justifyContent: 'center',
    marginBottom: 12,
  },
  advisorText: {
    fontFamily: fonts.sans,
    fontSize: 15,
    lineHeight: 23,
    color: 'rgba(244,238,228,0.85)',
    textAlign: 'center',
    marginTop: 10,
    marginBottom: 18,
  },
});
