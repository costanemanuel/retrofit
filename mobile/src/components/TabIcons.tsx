import { View } from 'react-native';

/**
 * Tab-bar icons drawn with plain Views (no icon library needed),
 * so they look the same on Android and iPhone.
 */

type IconProps = { color: string; size?: number };

export function WardrobeIcon({ color, size = 22 }: IconProps) {
  return (
    <View style={{ width: size, height: size, borderWidth: 1.6, borderColor: color, borderRadius: 4, flexDirection: 'row' }}>
      <View style={{ flex: 1, borderRightWidth: 1.6, borderColor: color, justifyContent: 'center', alignItems: 'flex-end', paddingRight: 2 }}>
        <View style={{ width: 2, height: 5, backgroundColor: color, borderRadius: 1 }} />
      </View>
      <View style={{ flex: 1, justifyContent: 'center', paddingLeft: 2 }}>
        <View style={{ width: 2, height: 5, backgroundColor: color, borderRadius: 1 }} />
      </View>
    </View>
  );
}

export function AddIcon({ color, size = 22 }: IconProps) {
  return (
    <View
      style={{
        width: size,
        height: size,
        borderRadius: size / 2,
        borderWidth: 1.6,
        borderColor: color,
        alignItems: 'center',
        justifyContent: 'center',
      }}
    >
      <View style={{ position: 'absolute', width: size * 0.45, height: 1.6, backgroundColor: color }} />
      <View style={{ position: 'absolute', width: 1.6, height: size * 0.45, backgroundColor: color }} />
    </View>
  );
}

export function AccountIcon({ color, size = 22 }: IconProps) {
  return (
    <View style={{ width: size, height: size, alignItems: 'center', justifyContent: 'flex-end' }}>
      <View style={{ width: size * 0.42, height: size * 0.42, borderRadius: size, borderWidth: 1.6, borderColor: color, marginBottom: 2 }} />
      <View
        style={{
          width: size * 0.8,
          height: size * 0.36,
          borderTopLeftRadius: size,
          borderTopRightRadius: size,
          borderWidth: 1.6,
          borderBottomWidth: 0,
          borderColor: color,
        }}
      />
    </View>
  );
}
