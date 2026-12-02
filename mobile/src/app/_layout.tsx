import { Inter_400Regular, Inter_500Medium, Inter_600SemiBold } from '@expo-google-fonts/inter';
import {
  PlayfairDisplay_400Regular_Italic,
  PlayfairDisplay_600SemiBold,
  PlayfairDisplay_600SemiBold_Italic,
} from '@expo-google-fonts/playfair-display';
import { useFonts } from 'expo-font';
import { Stack } from 'expo-router';
import { ActivityIndicator, StatusBar, View } from 'react-native';
import { SafeAreaProvider } from 'react-native-safe-area-context';

import { AuthProvider } from '../lib/auth';
import { colors, fonts } from '../theme';

/**
 * Root of the app (expo-router: every file in src/app is a screen, _layout.tsx wraps them).
 * Here we load the fonts, give every screen access to the login state (AuthProvider)
 * and declare the navigation stack: auth screens, the tab bar, the add/edit piece screens, the outfit journal and the capsule audit.
 */
export default function RootLayout() {
  const [fontsLoaded, fontError] = useFonts({
    PlayfairDisplay_400Regular_Italic,
    PlayfairDisplay_600SemiBold,
    PlayfairDisplay_600SemiBold_Italic,
    Inter_400Regular,
    Inter_500Medium,
    Inter_600SemiBold,
  });

  if (!fontsLoaded && !fontError) {
    return (
      <View style={{ flex: 1, backgroundColor: colors.bg, alignItems: 'center', justifyContent: 'center' }}>
        <ActivityIndicator color={colors.ink} />
      </View>
    );
  }

  const pieceScreen = {
    headerShown: true,
    animation: 'slide_from_right' as const,
    headerStyle: { backgroundColor: colors.bg },
    headerTintColor: colors.ink,
    headerShadowVisible: false,
    headerTitleStyle: { fontFamily: fonts.serifItalic, fontSize: 21 },
    headerBackButtonDisplayMode: 'minimal' as const,
  };

  return (
    <SafeAreaProvider>
      <AuthProvider>
        <StatusBar barStyle="dark-content" backgroundColor="transparent" translucent />
        <Stack screenOptions={{ headerShown: false, contentStyle: { backgroundColor: colors.bg }, animation: 'fade' }}>
          <Stack.Screen name="index" />
          <Stack.Screen name="login" />
          <Stack.Screen name="register" options={{ animation: 'slide_from_right' }} />
          <Stack.Screen name="(tabs)" />
          <Stack.Screen name="item/new" options={{ ...pieceScreen, title: 'New piece' }} />
          <Stack.Screen name="item/[id]" options={{ ...pieceScreen, title: 'Piece' }} />
          <Stack.Screen name="journal/index" options={{ ...pieceScreen, title: 'Outfit Journal' }} />
          <Stack.Screen name="journal/new" options={{ ...pieceScreen, title: 'Log outfit' }} />
          <Stack.Screen name="audit" options={{ ...pieceScreen, title: 'Capsule Audit' }} />
        </Stack>
      </AuthProvider>
    </SafeAreaProvider>
  );
}
