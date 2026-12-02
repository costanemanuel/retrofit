import { router } from 'expo-router';
import { useEffect, useMemo, useState } from 'react';
import { ActivityIndicator, KeyboardAvoidingView, Pressable, ScrollView, StyleSheet, Text, TextInput, View } from 'react-native';
import { useSafeAreaInsets } from 'react-native-safe-area-context';

import { GarmentTile } from '../../components/GarmentTile';
import { Icon } from '../../components/Icon';
import { Button, Chip, ErrorText, Eyebrow, Field } from '../../components/ui';
import { cachedWardrobe, outfitsApi, wardrobeApi } from '../../lib/api';
import { photoUrl } from '../../lib/photo';
import type { WardrobeItem } from '../../lib/types';
import { CATEGORIES, itemCategory, itemColor, itemDetails, itemIcon, itemName, parseColors } from '../../lib/wardrobe';
import { colors, fonts, radius, space } from '../../theme';

/**
 * Log an outfit → POST /api/outfits { title, occasion, wornDate, notes, itemIds }.
 * You pick the date, the occasion and the pieces you wore from your own wardrobe.
 */

const OCCASIONS = [
  'Everyday / Smart Casual',
  'University / Work',
  'Formal / Tailored',
  'Date / Evening',
  'Weekend / Relaxed',
  'Gym / Active',
];

const toIso = (d: Date) => {
  const local = new Date(d.getTime() - d.getTimezoneOffset() * 60000);
  return local.toISOString().slice(0, 10);
};

export default function NewOutfitScreen() {
  const insets = useSafeAreaInsets();
  const [items, setItems] = useState<WardrobeItem[]>(() => cachedWardrobe() ?? []);
  const [loading, setLoading] = useState(() => cachedWardrobe() === null);
  const [dayOffset, setDayOffset] = useState(0); // 0 = today, -1 = yesterday…
  const [occasion, setOccasion] = useState(OCCASIONS[0]);
  const [title, setTitle] = useState('');
  const [notes, setNotes] = useState('');
  const [selected, setSelected] = useState<number[]>([]);
  const [category, setCategory] = useState<string | null>(null);
  const [query, setQuery] = useState('');
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    wardrobeApi
      .list()
      .then(setItems)
      .catch((e) => setError(e?.message ?? 'Could not load your wardrobe.'))
      .finally(() => setLoading(false));
  }, []);

  const date = useMemo(() => {
    const d = new Date();
    d.setDate(d.getDate() + dayOffset);
    return d;
  }, [dayOffset]);

  const dateLabel =
    dayOffset === 0
      ? 'Today'
      : dayOffset === -1
        ? 'Yesterday'
        : date.toLocaleDateString(undefined, { weekday: 'short', day: 'numeric', month: 'short' });

  const visible = useMemo(() => {
    const q = query.trim().toLowerCase();
    return items
      .filter((i) => !category || itemCategory(i) === category)
      .filter((i) => !q || `${itemName(i)} ${itemColor(i)} ${itemDetails(i)}`.toLowerCase().includes(q));
  }, [items, category, query]);

  const owned = useMemo(() => CATEGORIES.filter((c) => items.some((i) => itemCategory(i) === c.value)), [items]);

  function toggle(id: number) {
    setSelected((s) => (s.includes(id) ? s.filter((x) => x !== id) : [...s, id]));
  }

  async function save() {
    setError(null);
    if (selected.length === 0) return setError('Pick at least one piece you wore.');
    setSaving(true);
    try {
      await outfitsApi.create({
        title: title.trim() || `${occasion.split(' / ')[0]} look`,
        occasion,
        wornDate: toIso(date),
        notes: notes.trim(),
        itemIds: selected,
      });
      router.back();
    } catch (e: any) {
      setError(e?.message ?? 'Could not save the outfit.');
    } finally {
      setSaving(false);
    }
  }

  return (
    <KeyboardAvoidingView style={{ flex: 1 }} behavior="padding" keyboardVerticalOffset={insets.top + 56}>
      <ScrollView
        contentContainerStyle={{ paddingHorizontal: space.screen, paddingTop: 8, paddingBottom: insets.bottom + 40, gap: 24 }}
        keyboardShouldPersistTaps="handled"
      >
        {/* Date */}
        <View style={{ gap: 10 }}>
          <Eyebrow>Worn on</Eyebrow>
          <View style={styles.dateRow}>
            <Pressable style={styles.dateBtn} onPress={() => setDayOffset((d) => d - 1)} hitSlop={6}>
              <Icon name="chevron-left" size={20} color={colors.ink} />
            </Pressable>
            <View style={{ flex: 1, alignItems: 'center' }}>
              <Text style={styles.dateLabel}>{dateLabel}</Text>
              <Text style={styles.dateSub}>{toIso(date)}</Text>
            </View>
            <Pressable
              style={[styles.dateBtn, dayOffset === 0 && { opacity: 0.3 }]}
              disabled={dayOffset === 0}
              onPress={() => setDayOffset((d) => Math.min(0, d + 1))}
              hitSlop={6}
            >
              <Icon name="chevron-right" size={20} color={colors.ink} />
            </Pressable>
          </View>
        </View>

        {/* Occasion */}
        <View style={{ gap: 10 }}>
          <Eyebrow>Occasion</Eyebrow>
          <View style={styles.wrap}>
            {OCCASIONS.map((o) => (
              <Chip key={o} label={o} active={occasion === o} onPress={() => setOccasion(o)} />
            ))}
          </View>
        </View>

        {/* Pieces */}
        <View style={{ gap: 12 }}>
          <Eyebrow>{`Pieces you wore · ${selected.length} selected`}</Eyebrow>
          <View style={styles.search}>
            <Icon name="search" size={17} color={colors.muted} />
            <TextInput
              value={query}
              onChangeText={setQuery}
              placeholder="Search your wardrobe"
              placeholderTextColor="rgba(74,64,51,0.4)"
              style={styles.searchInput}
            />
          </View>
          <ScrollView horizontal showsHorizontalScrollIndicator={false} contentContainerStyle={{ gap: 8 }}>
            <Chip label="All" active={!category} onPress={() => setCategory(null)} />
            {owned.map((c) => (
              <Chip key={c.value} label={c.label} icon={c.icon} active={category === c.value} onPress={() => setCategory(category === c.value ? null : c.value)} />
            ))}
          </ScrollView>

          {loading ? (
            <ActivityIndicator color={colors.ink} style={{ marginVertical: 20 }} />
          ) : (
            <View style={styles.grid}>
              {visible.map((i) => {
                const on = selected.includes(i.id);
                return (
                  <Pressable key={i.id} onPress={() => toggle(i.id)} style={styles.cell}>
                    <View style={[styles.tileRing, on && styles.tileRingOn]}>
                      <GarmentTile icon={itemIcon(i)} swatches={parseColors(itemColor(i)).slice(0, 2)} size="sm" photo={photoUrl(i)} />
                      {on && (
                        <View style={styles.check}>
                          <Icon name="check" size={12} color={colors.goldLight} />
                        </View>
                      )}
                    </View>
                    <Text style={[styles.cellName, on && { color: colors.ink, fontFamily: fonts.sansSemi }]} numberOfLines={2}>
                      {itemName(i)}
                    </Text>
                    {!!itemDetails(i) && (
                      <Text style={[styles.cellDetails, on && { color: colors.ink }]} numberOfLines={2}>
                        {itemDetails(i)}
                      </Text>
                    )}
                  </Pressable>
                );
              })}
              {visible.length === 0 && <Text style={styles.none}>No pieces match.</Text>}
            </View>
          )}
        </View>

        <Field label="Title (optional)" value={title} onChangeText={setTitle} placeholder={`${occasion.split(' / ')[0]} look`} maxLength={120} />
        <Field
          label="Notes (optional)"
          value={notes}
          onChangeText={setNotes}
          placeholder="How it felt, compliments, what you'd change…"
          multiline
          maxLength={2000}
        />

        <View style={{ gap: 12 }}>
          <ErrorText>{error}</ErrorText>
          <Button title="Save to journal" icon="check" onPress={save} loading={saving} />
        </View>
      </ScrollView>
    </KeyboardAvoidingView>
  );
}

const styles = StyleSheet.create({
  wrap: { flexDirection: 'row', flexWrap: 'wrap', gap: 8 },
  dateRow: {
    flexDirection: 'row',
    alignItems: 'center',
    padding: 6,
    borderRadius: 999,
    backgroundColor: colors.surface,
    borderWidth: 1,
    borderColor: colors.line,
  },
  dateBtn: { width: 44, height: 44, borderRadius: 22, alignItems: 'center', justifyContent: 'center', backgroundColor: colors.bg },
  dateLabel: { fontFamily: fonts.serifBoldItalic, fontSize: 20, color: colors.ink },
  dateSub: { fontFamily: fonts.sans, fontSize: 11.5, color: colors.muted },
  search: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 10,
    height: 44,
    paddingHorizontal: 14,
    borderRadius: radius.pill,
    backgroundColor: colors.surface,
    borderWidth: 1,
    borderColor: colors.line,
  },
  searchInput: { flex: 1, fontFamily: fonts.sans, fontSize: 14.5, color: colors.text, paddingVertical: 0 },
  grid: { flexDirection: 'row', flexWrap: 'wrap', gap: 12 },
  cell: { width: '22%', gap: 5 },
  tileRing: { borderRadius: 17, padding: 2, borderWidth: 1.5, borderColor: 'transparent' },
  tileRingOn: { borderColor: colors.ink },
  check: {
    position: 'absolute',
    right: -4,
    top: -4,
    width: 20,
    height: 20,
    borderRadius: 10,
    backgroundColor: colors.ink,
    alignItems: 'center',
    justifyContent: 'center',
  },
  cellDetails: { fontFamily: fonts.sansMedium, fontSize: 9.5, lineHeight: 12, color: '#A9823F', textAlign: 'center', marginTop: -2 },
  cellName: { fontFamily: fonts.sans, fontSize: 10.5, lineHeight: 13, color: colors.text, textAlign: 'center' },
  none: { fontFamily: fonts.sans, fontSize: 13, color: colors.muted },
});
