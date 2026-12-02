import * as ImagePicker from 'expo-image-picker';
import { Alert } from 'react-native';

import { API_BASE } from '../config';
import type { WardrobeItem } from './types';

/**
 * Real photos of wardrobe pieces.
 * - The photo lives on the backend (GET /api/wardrobe/{id}/photo), not in the wardrobe list,
 *   so the list stays small. Each piece only says whether it has a photo (photoVersion).
 * - photoVersion changes on every upload; putting it in the URL (?v=...) means a new photo
 *   is never confused with the old one still in the phone's image cache.
 */
export function photoUrl(item: Pick<WardrobeItem, 'id' | 'photoVersion'>): string | null {
  return item.photoVersion ? `${API_BASE}/api/wardrobe/${item.id}/photo?v=${item.photoVersion}` : null;
}

export type PickedPhoto = { uri: string; mimeType: string; data: string };

async function pick(source: 'camera' | 'library'): Promise<PickedPhoto | null> {
  const permission =
    source === 'camera'
      ? await ImagePicker.requestCameraPermissionsAsync()
      : await ImagePicker.requestMediaLibraryPermissionsAsync();
  if (!permission.granted) {
    Alert.alert('Permission needed', `Allow access to the ${source === 'camera' ? 'camera' : 'photos'} in the phone settings.`);
    return null;
  }
  // Square crop, so the photo fits the square tiles in the wardrobe grid. The server shrinks it to 1000px.
  const options: ImagePicker.ImagePickerOptions = {
    mediaTypes: ['images'],
    allowsEditing: true,
    aspect: [1, 1],
    quality: 0.7,
    base64: true,
  };
  const result =
    source === 'camera' ? await ImagePicker.launchCameraAsync(options) : await ImagePicker.launchImageLibraryAsync(options);
  const asset = result.canceled ? null : result.assets?.[0];
  if (!asset?.base64) return null;
  return { uri: asset.uri, mimeType: asset.mimeType ?? 'image/jpeg', data: asset.base64 };
}

/** Asks "camera or gallery?" and returns the chosen photo (or null if cancelled). */
export function choosePhoto(): Promise<PickedPhoto | null> {
  return new Promise((resolve) => {
    Alert.alert(
      'Photo of the piece',
      'Take a clear photo of the piece on a plain background.',
      [
        { text: 'Take a photo', onPress: () => pick('camera').then(resolve, () => resolve(null)) },
        { text: 'Choose from gallery', onPress: () => pick('library').then(resolve, () => resolve(null)) },
        { text: 'Cancel', style: 'cancel', onPress: () => resolve(null) },
      ],
      { cancelable: true, onDismiss: () => resolve(null) },
    );
  });
}
