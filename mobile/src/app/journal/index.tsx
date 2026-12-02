import { router, useFocusEffect } from 'expo-router';
import { useCallback, useState } from 'react';
import { ActivityIndicator, Alert, FlatList, Pressable, RefreshControl, StyleSheet, Text, View } from 'react-native';
import { useSafeAreaInsets } from 'react-native-safe-area-context';

import { GarmentTile } from '../../components/GarmentTile';
import { GoldButton, GlassCard, GreenCard, Kicker } from '../../components/glossy';
import { Icon } from '../../components/Icon';
import { ErrorText } from '../../components/ui';
import { outfitsApi } from '../../lib/api';
import { photoUrl } from '../../lib/photo';
import type { OutfitLog } from '../../lib/types';
import { itemColor, itemDetails, itemIcon, itemName, parseColors } from '../../lib/wardrobe';
import { colors, fonts, space } from '../../theme';

/**
 * Outfit Journal — the same journal as on the website.
 * GET /api/outfits lists what you wore; each entry links to pieces from your wardrobe.
 * The AI stylist reads this journal too, so it knows what you wore recently.
 * Long-press an entry to delete it (DELETE /api/outfits/{id}).
 */

function formatDate(iso?: string | null) {
  if (!iso) return '';
  const d = new Date(`${iso}T12:00:00`);
  return d.toLocaleDateString(undefined, { weekday: 'short', day: 'numeric', month: 'long' });
}

export default function JournalScreen() {
  const insets = useSafeAreaInsets();
  const [logs, setLogs] = useState<OutfitLog[] | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [refreshing, setRefreshing] = useState(false);

  const load = useCallback(async () => {
    try {
      setError(null);
      const list = await outfitsApi.list();
      // Newest first
      setLogs([...list].sort((a, b) => (b.wornDate ?? '').localeCompare(a.wornDate ?? '') || b.id - a.id));
    } catch (e: any) {
      setError(e?.message ?? 'Could not load the journal.');
      setLogs((l) => l ?? []);
    } finally {
      setRefreshing(false);
    }
  }, []);

  useFocusEffect(
    useCallback(() => {
      void load();
    }, [load]),
  );

  function confirmDelete(log: OutfitLog) {
    Alert.alert('Delete this outfit?', log.title || formatDate(log.wornDate), [
      { text: 'Cancel', style: 'cancel' },
      {
        text: 'Delete',
        style: 'destructive',
        onPress: async () => {
          try {
            await outfitsApi.remove(log.id);
            setLogs((l) => (l ?? []).filter((x) => x.id !== log.id));
          } catch (e: any) {
            Alert.alert('Could not delete', e?.message ?? 'Try again.');
          }
        },
      },
    ]);
  }

  if (!logs) {
    return (
      <View style={styles.center}>
        <ActivityIndicator color={colors.ink} />
      </View>
    );
  }

  return (
    <FlatList
      data={logs}
      keyExtractor={(l) => String(l.id)}
      contentContainerStyle={{ paddingHorizontal: space.screen, paddingTop: 8, paddingBottom: insets.bottom + 40, gap: 14 }}
      refreshControl={
        <RefreshControl
          refreshing={refreshing}
          onRefresh={() => {
            setRefreshing(true);
            void load();
          }}
          tintColor={colors.ink}
          colors={[colors.ink]}
        />
      }
      ListHeaderComponent={
        <View style={{ gap: 14, marginBottom: 4 }}>
          <GreenCard>
            <Kicker light>What you wore</Kicker>
            <Text style={styles.heroTitle}>Outfit Journal</Text>
            <Text style={styles.heroMeta}>
              {logs.length} {logs.length === 1 ? 'outfit' : 'outfits'} logged · the stylist learns from them
            </Text>
            <GoldButton title="Log today's outfit" icon="plus" onPress={() => router.push('/journal/new')} style={{ marginTop: 16 }} />
          </GreenCard>
          <ErrorText>{error}</ErrorText>
        </View>
      }
      ListEmptyComponent={
        <View style={styles.empty}>
          <Icon name="calendar" size={40} color={colors.muted} />
          <Text style={styles.emptyTitle}>No outfits yet</Text>
          <Text style={styles.emptyText}>Log what you wear and see which pieces earn their place in your wardrobe.</Text>
        </View>
      }
      renderItem={({ item: log }) => (
        <Pressable onLongPress={() => confirmDelete(log)} delayLongPress={350}>
          <GlassCard style={{ gap: 12 }}>
            <View style={styles.logHead}>
              <View style={{ flex: 1, gap: 3 }}>
                <Text style={styles.logDate}>{formatDate(log.wornDate)}</Text>
                <Text style={styles.logTitle} numberOfLines={1}>
                  {log.title || 'Outfit'}
                </Text>
              </View>
              {!!log.occasion && (
                <View style={styles.occasionPill}>
                  <Text style={styles.occasionText} numberOfLines={1}>
                    {log.occasion.split(' / ')[0]}
                  </Text>
                </View>
              )}
            </View>

            <View style={styles.pieces}>
              {log.items.map((i) => (
                <View key={i.id} style={{ width: 64, gap: 4 }}>
                  <GarmentTile icon={itemIcon(i)} swatches={parseColors(itemColor(i)).slice(0, 1)} size="sm" photo={photoUrl(i)} />
                  <Text style={styles.pieceName} numberOfLines={1}>
                    {itemName(i)}
                  </Text>
                  {!!itemDetails(i) && (
                    <Text style={styles.pieceDetails} numberOfLines={1}>
                      {itemDetails(i)}
                    </Text>
                  )}
                </View>
              ))}
            </View>

            {!!log.notes && <Text style={styles.notes}>{log.notes}</Text>}
          </GlassCard>
        </Pressable>
      )}
    />
  );
}

const styles = StyleSheet.create({
  center: { flex: 1, alignItems: 'center', justifyContent: 'center', backgroundColor: colors.bg },
  heroTitle: { fontFamily: fonts.serifBoldItalic, fontSize: 32, lineHeight: 40, color: '#FFF8EC', marginTop: 6 },
  heroMeta: { fontFamily: fonts.sans, fontSize: 13.5, color: 'rgba(244,238,228,0.72)' },
  logHead: { flexDirection: 'row', alignItems: 'flex-start', gap: 10 },
  logDate: { fontFamily: fonts.sansSemi, fontSize: 10.5, letterSpacing: 1.8, color: '#7A6048', textTransform: 'uppercase' },
  logTitle: { fontFamily: fonts.serifBoldItalic, fontSize: 21, color: colors.ink },
  occasionPill: {
    maxWidth: 130,
    paddingHorizontal: 12,
    paddingVertical: 6,
    borderRadius: 999,
    backgroundColor: colors.ink,
  },
  occasionText: { fontFamily: fonts.sansMedium, fontSize: 11.5, color: colors.goldLight },
  pieces: { flexDirection: 'row', flexWrap: 'wrap', gap: 10 },
  pieceDetails: { fontFamily: fonts.sansMedium, fontSize: 9.5, color: '#A9823F', textAlign: 'center', marginTop: -3 },
  pieceName: { fontFamily: fonts.sans, fontSize: 10.5, color: colors.text, textAlign: 'center' },
  notes: { fontFamily: fonts.serifItalic, fontSize: 15, lineHeight: 22, color: colors.text },
  empty: { alignItems: 'center', gap: 10, paddingVertical: 48, paddingHorizontal: 20 },
  emptyTitle: { fontFamily: fonts.serifItalic, fontSize: 22, color: colors.ink },
  emptyText: { fontFamily: fonts.sans, fontSize: 14, lineHeight: 21, color: colors.muted, textAlign: 'center' },
});
