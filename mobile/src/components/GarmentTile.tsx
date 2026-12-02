import { Image } from 'expo-image';
import { useState } from 'react';
import { StyleSheet, View } from 'react-native';

import { useAuth } from '../lib/auth';
import { tileColors } from '../lib/colorUtils';
import type { Swatch as SwatchT } from '../lib/wardrobe';
import { Icon, type IconName } from './Icon';
import { Swatch } from './ui';

/**
 * The "picture" of a garment: its drawing (shirt, shoe, bag…) on a soft background
 * tinted with the garment's main color, plus small dots for its other colors.
 * If the piece has a real photo (photo = its URL), the photo fills the tile instead.
 * The photo URL needs the login token, so we send it as a header; while it loads you see
 * the tinted background, and if it fails we fall back to the drawing.
 */
export function GarmentTile({
  icon,
  swatches,
  size = 'md',
  photo,
}: {
  icon: IconName;
  swatches: SwatchT[];
  size?: 'sm' | 'md' | 'lg';
  photo?: string | null;
}) {
  const { token } = useAuth();
  const [failed, setFailed] = useState<string | null>(null);
  const main = swatches[0]?.hex ?? '#BFB3A0';
  const { background, icon: iconColor } = tileColors(main);
  const big = size === 'lg';
  const small = size === 'sm';
  const showPhoto = !!photo && failed !== photo;

  return (
    <View
      style={[
        styles.tile,
        { backgroundColor: background },
        big && styles.tileLg,
        big && showPhoto && { aspectRatio: 1 },
        small && styles.tileSm,
      ]}
    >
      {showPhoto ? (
        <Image
          source={{ uri: photo!, headers: token && photo!.startsWith('http') ? { Authorization: `Bearer ${token}` } : undefined }}
          cachePolicy="memory-disk"
          contentFit="cover"
          transition={200}
          style={StyleSheet.absoluteFill}
          onError={() => setFailed(photo!)}
        />
      ) : (
        <Icon name={icon} size={big ? 88 : small ? 34 : 62} color={iconColor} />
      )}
      {!showPhoto && swatches.length > 0 && (
        <View style={[styles.dots, small && { left: 6, bottom: 6 }]}>
          {swatches.map((s) => (
            <Swatch key={s.hex + s.name} hex={s.hex} size={big ? 16 : small ? 8 : 12} />
          ))}
        </View>
      )}
    </View>
  );
}

const styles = StyleSheet.create({
  tile: {
    aspectRatio: 1,
    borderRadius: 18,
    alignItems: 'center',
    justifyContent: 'center',
    overflow: 'hidden',
  },
  tileLg: { aspectRatio: 1.6, borderRadius: 22 },
  tileSm: { borderRadius: 14 },
  dots: { position: 'absolute', left: 10, bottom: 10, flexDirection: 'row', gap: 4 },
});
