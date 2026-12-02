import { router } from 'expo-router';
import { useEffect, useMemo, useState } from 'react';
import { ActivityIndicator, ScrollView, StyleSheet, Text, View } from 'react-native';
import { useSafeAreaInsets } from 'react-native-safe-area-context';

import { GarmentTile } from '../components/GarmentTile';
import { GoldButton, GlassCard, GreenCard, Kicker } from '../components/glossy';
import { Icon } from '../components/Icon';
import { ErrorText, Swatch } from '../components/ui';
import { outfitsApi, statsApi, wardrobeApi } from '../lib/api';
import { photoUrl } from '../lib/photo';
import type { OutfitLog, WardrobeItem, WornItem } from '../lib/types';
import {
  ALL_SEASON,
  CATEGORIES,
  itemCategory,
  itemColor,
  itemDetails,
  itemIcon,
  itemName,
  parseColors,
  parseSeasons,
  SEASONS,
} from '../lib/wardrobe';
import { colors, fonts, space } from '../theme';

/**
 * Capsule Audit — a health check of your wardrobe, like the website's audit.
 * Two numbers come from the backend's custom queries:
 *   GET /api/wardrobe/stats/most-worn  (JPQL: JOIN outfits, GROUP BY piece, ORDER BY COUNT)
 *   GET /api/wardrobe/stats/never-worn (JPQL: pieces with NOT EXISTS in any outfit)
 * The rest (seasons, categories, palette) is calculated on the phone from your wardrobe.
 */

const NEUTRALS = new Set([
  'Cream', 'Ivory White', 'Sand Beige', 'Camel', 'Taupe', 'Espresso Brown', 'Chocolate Brown',
  'Navy', 'Charcoal', 'Heather Grey', 'Black',
]);

export default function AuditScreen() {
  const insets = useSafeAreaInsets();
  const [items, setItems] = useState<WardrobeItem[] | null>(null);
  const [outfits, setOutfits] = useState<OutfitLog[]>([]);
  const [mostWorn, setMostWorn] = useState<WornItem[]>([]);
  const [neverWorn, setNeverWorn] = useState<WardrobeItem[]>([]);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    Promise.all([wardrobeApi.list(), outfitsApi.list(), statsApi.mostWorn(5), statsApi.neverWorn()])
      .then(([w, o, m, n]) => {
        setItems(w);
        setOutfits(o);
        setMostWorn(m);
        setNeverWorn(n);
      })
      .catch((e) => {
        setError(e?.message ?? 'Could not load the audit.');
        setItems((i) => i ?? []);
      });
  }, []);

  const stats = useMemo(() => {
    const list = items ?? [];
    const total = list.length || 1;

    const seasons = SEASONS.map((s) => ({
      label: s,
      count: list.filter((i) => (i.season || ALL_SEASON) === ALL_SEASON || parseSeasons(i.season).includes(s)).length,
    }));

    const categories = CATEGORIES.map((c) => ({ ...c, count: list.filter((i) => itemCategory(i) === c.value).length }));

    const colorCount = new Map<string, { hex: string; count: number }>();
    let neutralPieces = 0;
    for (const i of list) {
      const sw = parseColors(itemColor(i));
      if (sw[0] && NEUTRALS.has(sw[0].name)) neutralPieces++;
      for (const s of sw) {
        const prev = colorCount.get(s.name);
        colorCount.set(s.name, { hex: s.hex, count: (prev?.count ?? 0) + 1 });
      }
    }
    const palette = [...colorCount.entries()]
      .map(([name, v]) => ({ name, ...v }))
      .sort((a, b) => b.count - a.count)
      .slice(0, 8);

    const wornPct = list.length ? Math.round(((list.length - neverWorn.length) / list.length) * 100) : 0;
    const neutralPct = Math.round((neutralPieces / total) * 100);
    const missing = categories.filter((c) => c.count === 0 && c.value !== 'One-pieces').map((c) => c.label);

    return { seasons, categories, palette, wornPct, neutralPct, missing, total: list.length };
  }, [items, neverWorn]);

  if (!items) {
    return (
      <View style={styles.center}>
        <ActivityIndicator color={colors.ink} />
      </View>
    );
  }

  const maxSeason = Math.max(1, ...stats.seasons.map((s) => s.count));
  const maxCat = Math.max(1, ...stats.categories.map((c) => c.count));

  return (
    <ScrollView contentContainerStyle={{ paddingHorizontal: space.screen, paddingTop: 8, paddingBottom: insets.bottom + 40, gap: 16 }}>
      <ErrorText>{error}</ErrorText>

      {/* Summary */}
      <GreenCard>
        <Kicker light>Capsule audit</Kicker>
        <Text style={styles.heroTitle}>Your wardrobe, in numbers</Text>
        <View style={styles.summaryRow}>
          <Summary value={`${stats.total}`} label="pieces" />
          <Summary value={`${stats.wornPct}%`} label="worn at least once" />
          <Summary value={`${outfits.length}`} label="outfits logged" />
        </View>
      </GreenCard>

      {/* Most worn */}
      <GlassCard style={{ gap: 12 }}>
        <Kicker>Your hardest-working pieces</Kicker>
        {mostWorn.length === 0 ? (
          <Text style={styles.hint}>Log outfits in the journal to see which pieces you reach for most.</Text>
        ) : (
          mostWorn.map((w, idx) => (
            <View key={w.item.id} style={styles.wornRow}>
              <Text style={styles.rank}>{idx + 1}</Text>
              <View style={{ width: 48 }}>
                <GarmentTile icon={itemIcon(w.item)} swatches={parseColors(itemColor(w.item)).slice(0, 1)} size="sm" photo={photoUrl(w.item)} />
              </View>
              <View style={{ flex: 1 }}>
                <Text style={styles.wornName} numberOfLines={1}>
                  {itemName(w.item)}
                </Text>
                {!!itemDetails(w.item) && <Text style={styles.wornDetails}>{itemDetails(w.item)}</Text>}
              </View>
              <Text style={styles.wornCount}>{w.timesWorn}×</Text>
            </View>
          ))
        )}
      </GlassCard>

      {/* Never worn */}
      <GlassCard style={{ gap: 12 }}>
        <Kicker>{`Never worn · ${neverWorn.length}`}</Kicker>
        {neverWorn.length === 0 ? (
          <Text style={styles.hint}>Every piece has been worn at least once. Impeccable.</Text>
        ) : (
          <>
            <ScrollView horizontal showsHorizontalScrollIndicator={false} contentContainerStyle={{ gap: 10 }}>
              {neverWorn.map((i) => (
                <View key={i.id} style={{ width: 70, gap: 4 }}>
                  <GarmentTile icon={itemIcon(i)} swatches={parseColors(itemColor(i)).slice(0, 1)} size="sm" photo={photoUrl(i)} />
                  <Text style={styles.smallName} numberOfLines={2}>
                    {itemName(i)}
                  </Text>
                  {!!itemDetails(i) && (
                    <Text style={[styles.smallName, { color: '#A9823F' }]} numberOfLines={1}>
                      {itemDetails(i)}
                    </Text>
                  )}
                </View>
              ))}
            </ScrollView>
            <Text style={styles.hint}>Wear them this month, or let them go — a capsule keeps only what earns its place.</Text>
          </>
        )}
      </GlassCard>

      {/* Seasons */}
      <GlassCard style={{ gap: 12 }}>
        <Kicker>Season coverage</Kicker>
        {stats.seasons.map((s) => (
          <Bar key={s.label} label={s.label} value={s.count} max={maxSeason} />
        ))}
      </GlassCard>

      {/* Categories */}
      <GlassCard style={{ gap: 12 }}>
        <Kicker>Category balance</Kicker>
        {stats.categories.map((c) => (
          <Bar key={c.value} label={c.label} value={c.count} max={maxCat} icon={c.icon} />
        ))}
        {stats.missing.length > 0 && <Text style={styles.hint}>{`Missing: ${stats.missing.join(', ')}.`}</Text>}
      </GlassCard>

      {/* Palette */}
      <GlassCard style={{ gap: 12 }}>
        <Kicker>{`Your palette · ${stats.neutralPct}% neutral base`}</Kicker>
        <View style={styles.palette}>
          {stats.palette.map((c) => (
            <View key={c.name} style={styles.paletteItem}>
              <Swatch hex={c.hex} size={30} />
              <Text style={styles.smallName} numberOfLines={1}>
                {c.name}
              </Text>
              <Text style={styles.paletteCount}>{c.count}</Text>
            </View>
          ))}
        </View>
        <Text style={styles.hint}>
          {stats.neutralPct >= 60
            ? 'A strong neutral foundation — everything combines easily.'
            : 'Add more neutrals (navy, camel, grey, cream) so more pieces combine with each other.'}
        </Text>
      </GlassCard>

      <GoldButton
        title="Ask the stylist what to buy next"
        icon="sparkle"
        onPress={() => router.navigate({ pathname: '/stylist', params: { ask: 'Look at my wardrobe audit: what is missing and what should I buy next?' } })}
      />
    </ScrollView>
  );
}

function Summary({ value, label }: { value: string; label: string }) {
  return (
    <View style={{ flex: 1 }}>
      <Text style={styles.summaryValue}>{value}</Text>
      <Text style={styles.summaryLabel}>{label}</Text>
    </View>
  );
}

function Bar({ label, value, max, icon }: { label: string; value: number; max: number; icon?: Parameters<typeof Icon>[0]['name'] }) {
  return (
    <View style={styles.barRow}>
      {icon && <Icon name={icon} size={17} color={colors.ink} />}
      <Text style={styles.barLabel} numberOfLines={1}>
        {label}
      </Text>
      <View style={styles.barTrack}>
        <View style={[styles.barFill, { width: `${(value / max) * 100}%` }]} />
      </View>
      <Text style={styles.barValue}>{value}</Text>
    </View>
  );
}

const styles = StyleSheet.create({
  center: { flex: 1, alignItems: 'center', justifyContent: 'center', backgroundColor: colors.bg },
  heroTitle: { fontFamily: fonts.serifBoldItalic, fontSize: 28, lineHeight: 35, color: '#FFF8EC', marginTop: 6 },
  summaryRow: { flexDirection: 'row', gap: 10, marginTop: 16 },
  summaryValue: { fontFamily: fonts.serifItalic, fontSize: 30, color: '#FFF8EC' },
  summaryLabel: { fontFamily: fonts.sans, fontSize: 11.5, lineHeight: 15, color: 'rgba(244,238,228,0.7)' },
  hint: { fontFamily: fonts.sans, fontSize: 13.5, lineHeight: 20, color: colors.muted },
  wornRow: { flexDirection: 'row', alignItems: 'center', gap: 12 },
  rank: { width: 18, fontFamily: fonts.serifItalic, fontSize: 20, color: '#A9823F' },
  wornDetails: { fontFamily: fonts.sansMedium, fontSize: 11.5, color: '#A9823F', marginTop: 1 },
  wornName: { fontFamily: fonts.serif, fontSize: 15.5, color: colors.ink },
  wornCount: { fontFamily: fonts.sansSemi, fontSize: 14, color: colors.ink },
  smallName: { fontFamily: fonts.sans, fontSize: 10.5, lineHeight: 13, color: colors.text, textAlign: 'center' },
  barRow: { flexDirection: 'row', alignItems: 'center', gap: 10 },
  barLabel: { width: 100, fontFamily: fonts.sans, fontSize: 13.5, color: colors.text },
  barTrack: { flex: 1, height: 7, borderRadius: 4, backgroundColor: 'rgba(27,45,30,0.08)', overflow: 'hidden' },
  barFill: { height: 7, borderRadius: 4, backgroundColor: colors.ink },
  barValue: { width: 26, textAlign: 'right', fontFamily: fonts.sansSemi, fontSize: 13, color: colors.text },
  palette: { flexDirection: 'row', flexWrap: 'wrap', gap: 12 },
  paletteItem: { width: '21%', alignItems: 'center', gap: 4 },
  paletteCount: { fontFamily: fonts.sansSemi, fontSize: 11, color: colors.muted },
});
