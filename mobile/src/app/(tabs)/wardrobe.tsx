import { router, useFocusEffect } from 'expo-router';
import { useCallback, useMemo, useState } from 'react';
import {
  ActivityIndicator,
  Alert,
  FlatList,
  Pressable,
  RefreshControl,
  ScrollView,
  StyleSheet,
  Text,
  TextInput,
  useWindowDimensions,
  View,
} from 'react-native';
import { useSafeAreaInsets } from 'react-native-safe-area-context';

import { GarmentTile } from '../../components/GarmentTile';
import { GoldButton, GreenCard, Kicker } from '../../components/glossy';
import { Icon } from '../../components/Icon';
import { Button, Chip, ErrorText, Eyebrow, IconButton, StatusBarShield } from '../../components/ui';
import { cachedWardrobe, wardrobeApi } from '../../lib/api';
import { photoUrl } from '../../lib/photo';
import type { WardrobeItem } from '../../lib/types';
import {
  CATEGORIES,
  categoryLabel,
  itemCategory,
  itemColor,
  itemDetails,
  itemFabric,
  itemIcon,
  itemName,
  matchesSeason,
  parseColors,
  SEASONS,
} from '../../lib/wardrobe';
import { colors, fonts, radius, space, tabSpace } from '../../theme';

/**
 * My Wardrobe: GET /api/wardrobe once, then search/filter on the phone (instant, no extra requests).
 * Shown as a 2-column grid; each piece has its own drawing tinted with its color.
 * Tap = open/edit, long-press = delete.
 */
export default function WardrobeScreen() {
  const insets = useSafeAreaInsets();
  const [items, setItems] = useState<WardrobeItem[]>(() => cachedWardrobe() ?? []);
  const [loading, setLoading] = useState(() => cachedWardrobe() === null);
  const [refreshing, setRefreshing] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [query, setQuery] = useState('');
  const [category, setCategory] = useState<string | null>(null);
  const [season, setSeason] = useState<string | null>(null);
  const [showFilters, setShowFilters] = useState(false);

  const load = useCallback(async () => {
    try {
      setError(null);
      setItems(await wardrobeApi.list());
    } catch (e: any) {
      setError(e?.message ?? 'Could not load your wardrobe.');
    } finally {
      setLoading(false);
      setRefreshing(false);
    }
  }, []);

  // Reload every time the tab comes into view (e.g. after adding or editing a piece).
  useFocusEffect(
    useCallback(() => {
      void load();
    }, [load]),
  );

  const filtered = useMemo(() => {
    const q = query.trim().toLowerCase();
    return items
      .filter((i) => !category || itemCategory(i) === category)
      .filter((i) => matchesSeason(i, season))
      .filter((i) => {
        if (!q) return true;
        const haystack = [itemName(i), itemColor(i), itemFabric(i), i.fit, i.notes, categoryLabel(itemCategory(i))]
          .join(' ')
          .toLowerCase();
        return haystack.includes(q);
      });
  }, [items, query, category, season]);

  // Only show categories the user actually owns, in the website's order.
  const ownedCategories = useMemo(
    () => CATEGORIES.filter((c) => items.some((i) => itemCategory(i) === c.value)),
    [items],
  );

  function confirmDelete(item: WardrobeItem) {
    Alert.alert('Delete piece?', `“${itemName(item)}” will be removed from your wardrobe.`, [
      { text: 'Cancel', style: 'cancel' },
      {
        text: 'Delete',
        style: 'destructive',
        onPress: async () => {
          const before = items;
          setItems((list) => list.filter((i) => i.id !== item.id)); // optimistic: disappears instantly
          try {
            await wardrobeApi.remove(item.id);
          } catch (e: any) {
            setItems(before);
            Alert.alert('Could not delete', e?.message ?? 'Try again.');
          }
        },
      },
    ]);
  }

  const filtersActive = !!season;

  const header = (
    <View style={{ gap: 18, paddingBottom: 18 }}>
      {/* Glossy header, like the website's "My Sartorial Wardrobe" */}
      <GreenCard>
        <Kicker light>Private archive · Digital closet</Kicker>
        <Text style={styles.heroTitle}>My Wardrobe</Text>
        <Text style={styles.heroMeta}>
          {items.length} {items.length === 1 ? 'piece' : 'pieces'} · {ownedCategories.length}{' '}
          {ownedCategories.length === 1 ? 'category' : 'categories'}
        </Text>
        <GoldButton title="Add garment" icon="plus" onPress={() => router.push('/item/new')} style={{ marginTop: 16 }} />
        <Pressable
          onPress={() => router.push({ pathname: '/item/new', params: { scan: '1' } })}
          style={({ pressed }) => [styles.heroLink, { marginTop: 10, flex: 0 }, pressed && { opacity: 0.75 }]}
        >
          <Icon name="sparkle" size={17} color={colors.goldLight} />
          <Text style={[styles.heroLinkText, { color: colors.goldLight }]}>Scan a piece with AI</Text>
        </Pressable>
        <View style={styles.heroLinks}>
          <Pressable onPress={() => router.push('/journal')} style={({ pressed }) => [styles.heroLink, pressed && { opacity: 0.75 }]}>
            <Icon name="calendar" size={17} color="#FFF8EC" />
            <Text style={styles.heroLinkText}>Outfit journal</Text>
          </Pressable>
          <Pressable onPress={() => router.push('/audit')} style={({ pressed }) => [styles.heroLink, pressed && { opacity: 0.75 }]}>
            <Icon name="chart" size={17} color="#FFF8EC" />
            <Text style={styles.heroLinkText}>Capsule audit</Text>
          </Pressable>
        </View>
      </GreenCard>

      <View style={styles.searchRow}>
        <View style={styles.search}>
          <Icon name="search" size={18} color={colors.muted} />
          <TextInput
            value={query}
            onChangeText={setQuery}
            placeholder={`Search ${items.length} pieces`}
            placeholderTextColor="rgba(74,64,51,0.4)"
            style={styles.searchInput}
            returnKeyType="search"
          />
          {!!query && (
            <Pressable onPress={() => setQuery('')} hitSlop={8}>
              <Icon name="close" size={16} color={colors.muted} />
            </Pressable>
          )}
        </View>
        <IconButton
          name="sliders"
          onPress={() => setShowFilters((v) => !v)}
          badge={filtersActive}
          accessibilityLabel="Filters"
        />
      </View>

      {showFilters && (
        <View style={{ gap: 10 }}>
          <Eyebrow>Season</Eyebrow>
          <View style={styles.wrap}>
            <Chip label="Any" active={!season} onPress={() => setSeason(null)} />
            {SEASONS.map((s) => (
              <Chip key={s} label={s} active={season === s} onPress={() => setSeason(season === s ? null : s)} />
            ))}
          </View>
        </View>
      )}

      {ownedCategories.length > 1 && (
        <ScrollView
          horizontal
          showsHorizontalScrollIndicator={false}
          contentContainerStyle={styles.chipRow}
          style={{ marginHorizontal: -space.screen }}
        >
          <Chip label="All" active={!category} onPress={() => setCategory(null)} />
          {ownedCategories.map((c) => (
            <Chip
              key={c.value}
              label={c.label}
              icon={c.icon}
              active={category === c.value}
              onPress={() => setCategory(category === c.value ? null : c.value)}
            />
          ))}
        </ScrollView>
      )}

      <ErrorText>{error}</ErrorText>
    </View>
  );

  if (loading) {
    return (
      <View style={styles.center}>
        <ActivityIndicator color={colors.ink} />
      </View>
    );
  }

  return (
    <View style={{ flex: 1 }}>
      <StatusBarShield />
      <FlatList
        data={filtered}
        keyExtractor={(i) => String(i.id)}
        numColumns={2}
        columnWrapperStyle={{ gap: 12 }}
        ListHeaderComponent={header}
        contentContainerStyle={{ paddingTop: insets.top + 14, paddingHorizontal: space.screen, paddingBottom: tabSpace(insets.bottom), gap: 18 }}
        keyboardShouldPersistTaps="handled"
        keyboardDismissMode="on-drag"
        initialNumToRender={8}
        maxToRenderPerBatch={8}
        windowSize={7}
        removeClippedSubviews
        refreshControl={
          <RefreshControl
            refreshing={refreshing}
            onRefresh={() => {
              setRefreshing(true);
              void load();
            }}
            tintColor={colors.ink}
            colors={[colors.ink]}
            progressViewOffset={insets.top}
          />
        }
        renderItem={({ item }) => (
          <ItemCard
            item={item}
            onPress={() => router.push({ pathname: '/item/[id]', params: { id: String(item.id) } })}
            onLongPress={() => confirmDelete(item)}
          />
        )}
        ListEmptyComponent={
          <View style={styles.empty}>
            <Icon name="hanger" size={44} color={colors.muted} />
            <Text style={styles.emptyTitle}>{items.length ? 'Nothing matches' : 'Your wardrobe is empty'}</Text>
            <Text style={styles.emptyText}>
              {items.length
                ? 'Try another search or clear the filters.'
                : 'Add the pieces you own. The stylist uses them to build your outfits.'}
            </Text>
            {!items.length && (
              <Button title="Add your first piece" icon="plus" onPress={() => router.push('/item/new')} style={{ marginTop: 10 }} />
            )}
          </View>
        }
      />
    </View>
  );
}

function ItemCard({ item, onPress, onLongPress }: { item: WardrobeItem; onPress: () => void; onLongPress: () => void }) {
  const { width } = useWindowDimensions();
  const cardWidth = (width - space.screen * 2 - 12) / 2;
  const details = itemDetails(item);
  return (
    <Pressable
      onPress={onPress}
      onLongPress={onLongPress}
      delayLongPress={350}
      style={({ pressed }) => [styles.card, { width: cardWidth }, pressed && { opacity: 0.85, transform: [{ scale: 0.98 }] }]}
    >
      <GarmentTile icon={itemIcon(item)} swatches={parseColors(itemColor(item))} photo={photoUrl(item)} />
      <View style={{ gap: 2, paddingHorizontal: 2 }}>
        <Text style={styles.cardName} numberOfLines={1}>
          {itemName(item)}
        </Text>
        <Text style={styles.cardDetails} numberOfLines={1}>
          {details || categoryLabel(itemCategory(item))}
        </Text>
      </View>
    </Pressable>
  );
}

const styles = StyleSheet.create({
  center: { flex: 1, alignItems: 'center', justifyContent: 'center', backgroundColor: colors.bg },
  heroTitle: { fontFamily: fonts.serifBoldItalic, fontSize: 34, lineHeight: 42, color: '#FFF8EC', marginTop: 6 },
  heroLinks: { flexDirection: 'row', gap: 10, marginTop: 10 },
  heroLink: {
    flex: 1,
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'center',
    gap: 8,
    paddingVertical: 12,
    borderRadius: 999,
    borderWidth: 1,
    borderColor: 'rgba(229,201,155,0.45)',
    backgroundColor: 'rgba(255,248,236,0.08)',
  },
  heroLinkText: { fontFamily: fonts.sansSemi, fontSize: 13.5, color: '#FFF8EC' },
  heroMeta: { fontFamily: fonts.sans, fontSize: 13.5, color: 'rgba(244,238,228,0.72)' },
  searchRow: { flexDirection: 'row', alignItems: 'center', gap: 10 },
  search: {
    flex: 1,
    flexDirection: 'row',
    alignItems: 'center',
    gap: 10,
    height: 46,
    paddingHorizontal: 16,
    backgroundColor: colors.surface,
    borderRadius: radius.pill,
    borderWidth: 1,
    borderColor: colors.line,
  },
  searchInput: { flex: 1, fontFamily: fonts.sans, fontSize: 15, color: colors.text, paddingVertical: 0 },
  wrap: { flexDirection: 'row', flexWrap: 'wrap', gap: 8 },
  chipRow: { gap: 8, paddingHorizontal: space.screen },
  card: { gap: 10 },
  cardName: { fontFamily: fonts.serif, fontSize: 15.5, color: colors.ink },
  cardDetails: { fontFamily: fonts.sans, fontSize: 12.5, color: colors.muted },
  empty: { alignItems: 'center', gap: 10, paddingVertical: 56, paddingHorizontal: 16 },
  emptyTitle: { fontFamily: fonts.serifItalic, fontSize: 22, color: colors.ink, marginTop: 4 },
  emptyText: { fontFamily: fonts.sans, fontSize: 14, lineHeight: 21, color: colors.muted, textAlign: 'center' },
});
