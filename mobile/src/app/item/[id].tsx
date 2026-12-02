import { router, Stack, useLocalSearchParams } from 'expo-router';
import { useEffect, useState } from 'react';
import { ActivityIndicator, Alert, KeyboardAvoidingView, ScrollView, Text, View } from 'react-native';
import { useSafeAreaInsets } from 'react-native-safe-area-context';

import { ItemForm } from '../../components/ItemForm';
import { Button, ErrorText, LinkRow } from '../../components/ui';
import { cachedWardrobe, wardrobeApi } from '../../lib/api';
import { choosePhoto, photoUrl } from '../../lib/photo';
import type { WardrobeItem } from '../../lib/types';
import { itemName, itemToForm } from '../../lib/wardrobe';
import { colors, fonts, space } from '../../theme';

/**
 * One piece. The id comes from the address (/item/42) — that's what [id] in the file name means.
 * Save → PUT /api/wardrobe/{id}; Delete → DELETE /api/wardrobe/{id};
 * "Ask the stylist" opens the AI chat with a question about this piece already typed.
 * Photo → PUT /api/wardrobe/{id}/photo right away (base64); the server shrinks it and stores it.
 */
export default function EditItemScreen() {
  const { id } = useLocalSearchParams<{ id: string }>();
  const insets = useSafeAreaInsets();
  // Show the piece instantly from memory, then confirm it with the server.
  const [item, setItem] = useState<WardrobeItem | null>(
    () => cachedWardrobe()?.find((i) => String(i.id) === String(id)) ?? null,
  );
  const [error, setError] = useState<string | null>(null);
  const [photoBusy, setPhotoBusy] = useState(false);

  useEffect(() => {
    wardrobeApi
      .list()
      .then((list) => {
        const found = list.find((i) => String(i.id) === String(id));
        if (found) setItem((current) => current ?? found);
        else setError('This piece no longer exists.');
      })
      .catch((e) => setError(e?.message ?? 'Could not load the piece.'));
  }, [id]);

  async function changePhoto() {
    if (!item) return;
    const picked = await choosePhoto();
    if (!picked) return;
    setPhotoBusy(true);
    try {
      setItem(await wardrobeApi.setPhoto(item.id, { mimeType: picked.mimeType, data: picked.data }));
    } catch (e: any) {
      Alert.alert('Could not upload the photo', e?.message ?? 'Try again.');
    } finally {
      setPhotoBusy(false);
    }
  }

  function removePhoto() {
    if (!item) return;
    Alert.alert('Remove photo?', 'The piece will show its drawing again.', [
      { text: 'Cancel', style: 'cancel' },
      {
        text: 'Remove',
        style: 'destructive',
        onPress: async () => {
          setPhotoBusy(true);
          try {
            setItem(await wardrobeApi.removePhoto(item.id));
          } catch (e: any) {
            Alert.alert('Could not remove the photo', e?.message ?? 'Try again.');
          } finally {
            setPhotoBusy(false);
          }
        },
      },
    ]);
  }

  function confirmDelete() {
    if (!item) return;
    Alert.alert('Delete piece?', `“${itemName(item)}” will be removed from your wardrobe.`, [
      { text: 'Cancel', style: 'cancel' },
      {
        text: 'Delete',
        style: 'destructive',
        onPress: async () => {
          try {
            await wardrobeApi.remove(item.id);
            router.back();
          } catch (e: any) {
            Alert.alert('Could not delete', e?.message ?? 'Try again.');
          }
        },
      },
    ]);
  }

  if (!item) {
    return (
      <View style={{ flex: 1, alignItems: 'center', justifyContent: 'center', padding: 24, backgroundColor: colors.bg }}>
        {error ? <ErrorText>{error}</ErrorText> : <ActivityIndicator color={colors.ink} />}
      </View>
    );
  }

  return (
    <KeyboardAvoidingView style={{ flex: 1 }} behavior="padding" keyboardVerticalOffset={insets.top + 56}>
      <Stack.Screen options={{ title: itemName(item) }} />
      <ScrollView
        contentContainerStyle={{ paddingHorizontal: space.screen, paddingTop: 8, paddingBottom: insets.bottom + 40, gap: 16 }}
        keyboardShouldPersistTaps="handled"
      >
        <LinkRow
          icon="sparkle"
          label="Ask the stylist what to wear with it"
          onPress={() =>
            router.navigate({ pathname: '/stylist', params: { ask: `What should I wear with my ${itemName(item)}?` } })
          }
        />
        <ItemForm
          initial={itemToForm(item)}
          submitLabel="Save changes"
          photo={photoUrl(item)}
          photoBusy={photoBusy}
          onChoosePhoto={changePhoto}
          onRemovePhoto={removePhoto}
          onSubmit={async (payload) => {
            await wardrobeApi.update(item.id, payload);
            router.back();
          }}
          footer={<Button title="Delete piece" icon="trash" variant="danger" onPress={confirmDelete} />}
        />
        {item.addedAt && (
          <Text style={{ fontFamily: fonts.sans, color: colors.muted, fontSize: 12.5, textAlign: 'center' }}>
            In your wardrobe since {new Date(item.addedAt).toLocaleDateString()}
          </Text>
        )}
      </ScrollView>
    </KeyboardAvoidingView>
  );
}
