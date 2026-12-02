import { Image } from 'expo-image';
import { router, useLocalSearchParams } from 'expo-router';
import { useEffect, useRef, useState } from 'react';
import { ActivityIndicator, Alert, KeyboardAvoidingView, ScrollView, StyleSheet, Text, View } from 'react-native';
import { useSafeAreaInsets } from 'react-native-safe-area-context';

import { GoldButton, GreenCard, Kicker } from '../../components/glossy';
import { Icon } from '../../components/Icon';
import { ItemForm } from '../../components/ItemForm';
import { wardrobeApi } from '../../lib/api';
import { choosePhoto, type PickedPhoto } from '../../lib/photo';
import type { WardrobePayload } from '../../lib/types';
import { DEFAULT_FORM, scanToForm } from '../../lib/wardrobe';
import { colors, fonts, space } from '../../theme';

/**
 * New piece → POST /api/wardrobe, then back to the wardrobe.
 *
 * "Scan with AI": you take a photo, POST /api/wardrobe/scan sends it to Gemini, which recognises the piece
 * and returns name, category, colors, fabric, pattern, fit and seasons. We put those into the form and keep
 * the photo attached, so you only check the details and tap Save.
 * (Opening this screen with ?scan=1 — the wardrobe's "Scan with AI" button — starts the camera right away.)
 *
 * A photo stays on the phone until the piece exists (we need its id), then PUT /api/wardrobe/{id}/photo.
 */
export default function NewItemScreen() {
  const insets = useSafeAreaInsets();
  const { scan } = useLocalSearchParams<{ scan?: string }>();
  const [photo, setPhoto] = useState<PickedPhoto | null>(null);
  const [form, setForm] = useState<WardrobePayload>(DEFAULT_FORM);
  const [formKey, setFormKey] = useState(0); // changing it rebuilds the form with the AI's values
  const [scanning, setScanning] = useState(false);
  const [scanned, setScanned] = useState(false);
  const started = useRef(false);

  async function startScan() {
    const picked = await choosePhoto();
    if (!picked) return;
    setPhoto(picked);
    setScanning(true);
    try {
      const result = await wardrobeApi.scan({ mimeType: picked.mimeType, data: picked.data });
      setForm(scanToForm(result));
      setFormKey((k) => k + 1);
      setScanned(true);
    } catch (e: any) {
      Alert.alert('Could not recognise the piece', `${e?.message ?? 'Try again.'} You can still fill it in by hand — the photo stays attached.`);
    } finally {
      setScanning(false);
    }
  }

  useEffect(() => {
    if (scan && !started.current) {
      started.current = true;
      void startScan();
    }
  }, [scan]);

  return (
    <KeyboardAvoidingView style={{ flex: 1 }} behavior="padding" keyboardVerticalOffset={insets.top + 56}>
      <ScrollView
        contentContainerStyle={{ paddingHorizontal: space.screen, paddingTop: 8, paddingBottom: insets.bottom + 40, gap: 22 }}
        keyboardShouldPersistTaps="handled"
      >
        {scanning ? (
          <View style={styles.scanning}>
            {photo && <Image source={{ uri: photo.uri }} style={StyleSheet.absoluteFill} contentFit="cover" />}
            <View style={styles.scanningShade}>
              <ActivityIndicator color={colors.goldLight} size="large" />
              <Text style={styles.scanningTitle}>Identifying the piece…</Text>
              <Text style={styles.scanningText}>The AI is reading the color, fabric, pattern and fit.</Text>
            </View>
          </View>
        ) : scanned ? (
          <View style={styles.doneBanner}>
            <Icon name="sparkle" size={18} color="#A9823F" />
            <Text style={styles.doneText}>Filled in by AI — check the details, then save.</Text>
            <Text style={styles.again} onPress={startScan}>
              Scan again
            </Text>
          </View>
        ) : (
          <GreenCard>
            <Kicker light>AI scan</Kicker>
            <Text style={styles.heroTitle}>Photograph it.{'\n'}We fill in the rest.</Text>
            <Text style={styles.heroText}>Name, category, colors, fabric and fit, recognised from one photo.</Text>
            <GoldButton title="Scan with AI" icon="camera" onPress={startScan} style={{ marginTop: 16 }} />
          </GreenCard>
        )}

        <ItemForm
          key={formKey}
          initial={form}
          submitLabel="Save piece"
          photo={photo?.uri}
          onChoosePhoto={async () => {
            const picked = await choosePhoto();
            if (picked) setPhoto(picked);
          }}
          onRemovePhoto={() => setPhoto(null)}
          onSubmit={async (payload) => {
            const created = await wardrobeApi.create(payload);
            if (photo) {
              try {
                await wardrobeApi.setPhoto(created.id, { mimeType: photo.mimeType, data: photo.data });
              } catch (e: any) {
                Alert.alert('Piece saved, photo not uploaded', `${e?.message ?? ''} Open the piece to try again.`);
              }
            }
            router.back();
          }}
        />
      </ScrollView>
    </KeyboardAvoidingView>
  );
}

const styles = StyleSheet.create({
  heroTitle: { fontFamily: fonts.serifBoldItalic, fontSize: 27, lineHeight: 34, color: '#FFF8EC', marginTop: 6 },
  heroText: { fontFamily: fonts.sans, fontSize: 13.5, lineHeight: 20, color: 'rgba(244,238,228,0.75)', marginTop: 8 },
  scanning: { aspectRatio: 1, borderRadius: 22, overflow: 'hidden', backgroundColor: colors.ink },
  scanningShade: {
    flex: 1,
    alignItems: 'center',
    justifyContent: 'center',
    gap: 10,
    padding: 24,
    backgroundColor: 'rgba(27,45,30,0.62)',
  },
  scanningTitle: { fontFamily: fonts.serifBoldItalic, fontSize: 24, color: '#FFF8EC' },
  scanningText: { fontFamily: fonts.sans, fontSize: 13.5, color: 'rgba(244,238,228,0.8)', textAlign: 'center' },
  doneBanner: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 10,
    padding: 14,
    borderRadius: 16,
    backgroundColor: 'rgba(229,201,155,0.22)',
    borderWidth: 1,
    borderColor: 'rgba(169,130,63,0.35)',
  },
  doneText: { flex: 1, fontFamily: fonts.sansMedium, fontSize: 13.5, lineHeight: 19, color: colors.ink },
  again: { fontFamily: fonts.sansSemi, fontSize: 13.5, color: '#A9823F' },
});
