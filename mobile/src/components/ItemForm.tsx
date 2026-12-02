import { useState, type ReactNode } from 'react';
import { Pressable, StyleSheet, Text, View } from 'react-native';

import type { WardrobePayload } from '../lib/types';
import {
  CATEGORIES,
  FABRICS,
  fitOptionsFor,
  formatColors,
  formatSeasons,
  garmentIcon,
  PALETTE,
  parseColors,
  parseSeasons,
  PATTERNS,
  SEASONS,
  type Swatch as SwatchT,
} from '../lib/wardrobe';
import { colors, fonts } from '../theme';
import { GarmentTile } from './GarmentTile';
import { Button, Chip, ErrorText, Eyebrow, Field } from './ui';

/**
 * The form for one piece of clothing, used by both "New piece" and "Edit piece".
 * The tile at the top is a live preview: it changes as you pick the category, type and colors.
 * On save it calls onSubmit(payload) with exactly the JSON the backend expects.
 * Optional real photo: if the screen passes onChoosePhoto, a button under the tile lets you
 * attach a photo; once there is one, it replaces the drawing in the tile.
 */

type Props = {
  initial: WardrobePayload;
  submitLabel: string;
  onSubmit: (payload: WardrobePayload) => Promise<void>;
  footer?: ReactNode;
  photo?: string | null;
  photoBusy?: boolean;
  onChoosePhoto?: () => void;
  onRemovePhoto?: () => void;
};

const MAX_COLORS = 3;

export function ItemForm({ initial, submitLabel, onSubmit, footer, photo, photoBusy, onChoosePhoto, onRemovePhoto }: Props) {
  const [form, setForm] = useState<WardrobePayload>(initial);
  const [selectedColors, setSelectedColors] = useState<SwatchT[]>(() => parseColors(initial.color));
  const [seasons, setSeasons] = useState<string[]>(() => parseSeasons(initial.season));
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const fit = fitOptionsFor(form.category);
  const set = <K extends keyof WardrobePayload>(key: K, value: WardrobePayload[K]) =>
    setForm((f) => ({ ...f, [key]: value }));

  // Switching category: shoes/accessories get their own "style/type" list and default to leather.
  function changeCategory(category: string) {
    const next = fitOptionsFor(category);
    setForm((f) => {
      const special = category === 'Footwear' || category === 'Accessories';
      const wasSpecial = f.category === 'Footwear' || f.category === 'Accessories';
      return {
        ...f,
        category,
        fit: next.options.includes(f.fit) ? f.fit : special ? next.options[0] : 'Regular Fit',
        fabric: special && !wasSpecial ? 'Leather' : f.fabric,
      };
    });
  }

  function toggleColor(swatch: SwatchT) {
    setSelectedColors((current) => {
      if (current.some((c) => c.hex === swatch.hex)) return current.filter((c) => c.hex !== swatch.hex);
      if (current.length >= MAX_COLORS) return [...current.slice(1), swatch];
      return [...current, swatch];
    });
  }

  function toggleSeason(season: string) {
    setSeasons((s) => (s.includes(season) ? s.filter((x) => x !== season) : [...s, season]));
  }

  async function submit() {
    setError(null);
    if (!form.customName.trim()) return setError('Give the piece a name, e.g. “Navy chalk-stripe suit”.');
    if (selectedColors.length === 0) return setError('Pick at least one color.');
    setSaving(true);
    try {
      await onSubmit({
        ...form,
        customName: form.customName.trim(),
        notes: form.notes.trim(),
        color: formatColors(selectedColors),
        season: formatSeasons(seasons),
      });
    } catch (e: any) {
      setError(e?.message ?? 'Could not save the piece.');
    } finally {
      setSaving(false);
    }
  }

  return (
    <View style={{ gap: 28 }}>
      <View style={{ gap: 12 }}>
        <GarmentTile size="lg" icon={garmentIcon(form.category, form.fit, form.customName)} swatches={selectedColors} photo={photo} />
        {onChoosePhoto && (
          <View style={styles.photoRow}>
            <Button
              title={photo ? 'Change photo' : 'Add a real photo'}
              icon="camera"
              variant="secondary"
              loading={photoBusy}
              onPress={onChoosePhoto}
              style={{ flex: 1 }}
            />
            {photo && onRemovePhoto && !photoBusy && (
              <Button title="Remove" icon="trash" variant="danger" onPress={onRemovePhoto} style={{ paddingHorizontal: 18 }} />
            )}
          </View>
        )}
        <Text style={styles.previewCaption} numberOfLines={1}>
          {[form.fabric, form.pattern !== 'Solid' ? form.pattern : null, form.fit].filter(Boolean).join(' · ')}
        </Text>
      </View>

      <Field
        label="Name"
        value={form.customName}
        onChangeText={(v) => set('customName', v)}
        placeholder="e.g. Camel overcoat"
        maxLength={100}
      />

      <Section label="Category">
        <Wrap>
          {CATEGORIES.map((c) => (
            <Chip
              key={c.value}
              label={c.label}
              icon={c.icon}
              active={form.category === c.value}
              onPress={() => changeCategory(c.value)}
            />
          ))}
        </Wrap>
      </Section>

      <Section label={fit.label}>
        <Wrap>
          {fit.options.map((o) => (
            <Chip key={o} label={o} active={form.fit === o} onPress={() => set('fit', o)} />
          ))}
        </Wrap>
      </Section>

      <Section label={`Colors · ${selectedColors.length}/${MAX_COLORS}`}>
        <View style={styles.palette}>
          {PALETTE.map((p) => {
            const index = selectedColors.findIndex((c) => c.hex === p.hex);
            const active = index >= 0;
            return (
              <Pressable
                key={p.hex}
                onPress={() => toggleColor(p)}
                accessibilityLabel={p.name}
                style={[styles.paletteRing, active && styles.paletteRingActive]}
              >
                <View style={[styles.paletteDot, { backgroundColor: p.hex }]}>
                  {active && (
                    <Text style={[styles.paletteNumber, { color: p.hex === '#FAFAFA' || p.hex === '#F3EAD9' ? colors.ink : '#fff' }]}>
                      {index + 1}
                    </Text>
                  )}
                </View>
              </Pressable>
            );
          })}
        </View>
        <Text style={styles.hint}>
          {selectedColors.length ? selectedColors.map((c) => c.name).join('  +  ') : 'Tap up to three colors, main color first.'}
        </Text>
      </Section>

      <Section label="Fabric">
        <Wrap>
          {FABRICS.map((f) => (
            <Chip key={f} label={f} active={form.fabric === f} onPress={() => set('fabric', f)} />
          ))}
        </Wrap>
      </Section>

      <Section label="Pattern">
        <Wrap>
          {PATTERNS.map((p) => (
            <Chip key={p} label={p} active={form.pattern === p} onPress={() => set('pattern', p)} />
          ))}
        </Wrap>
      </Section>

      <Section label="Season">
        <Wrap>
          <Chip label="All-Season" active={seasons.length === 0} onPress={() => setSeasons([])} />
          {SEASONS.map((s) => (
            <Chip key={s} label={s} active={seasons.includes(s)} onPress={() => toggleSeason(s)} />
          ))}
        </Wrap>
      </Section>

      <Field
        label="Notes"
        value={form.notes}
        onChangeText={(v) => set('notes', v)}
        placeholder="Brand, tailor, how it fits, what it pairs with…"
        multiline
        maxLength={500}
      />

      <View style={{ gap: 12 }}>
        <ErrorText>{error}</ErrorText>
        <Button title={submitLabel} icon="check" onPress={submit} loading={saving} />
        {footer}
      </View>
    </View>
  );
}

function Section({ label, children }: { label: string; children: ReactNode }) {
  return (
    <View style={{ gap: 12 }}>
      <Eyebrow>{label}</Eyebrow>
      {children}
    </View>
  );
}

function Wrap({ children }: { children: ReactNode }) {
  return <View style={styles.wrap}>{children}</View>;
}

const styles = StyleSheet.create({
  wrap: { flexDirection: 'row', flexWrap: 'wrap', gap: 8 },
  photoRow: { flexDirection: 'row', gap: 10 },
  previewCaption: { fontFamily: fonts.sans, fontSize: 13, color: colors.muted, textAlign: 'center' },
  palette: { flexDirection: 'row', flexWrap: 'wrap', gap: 8 },
  paletteRing: { padding: 3, borderRadius: 24, borderWidth: 1.5, borderColor: 'transparent' },
  paletteRingActive: { borderColor: colors.ink },
  paletteDot: {
    width: 34,
    height: 34,
    borderRadius: 17,
    borderWidth: 1,
    borderColor: 'rgba(0,0,0,0.12)',
    alignItems: 'center',
    justifyContent: 'center',
  },
  paletteNumber: { fontFamily: fonts.sansSemi, fontSize: 12 },
  hint: { fontFamily: fonts.sans, fontSize: 13, color: colors.muted },
});
