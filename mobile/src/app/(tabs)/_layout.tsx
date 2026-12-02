import { LinearGradient } from 'expo-linear-gradient';
import { Redirect, Tabs } from 'expo-router';
import { StyleSheet } from 'react-native';
import { useSafeAreaInsets } from 'react-native-safe-area-context';

import { Icon, type IconName } from '../../components/Icon';
import { useAuth } from '../../lib/auth';
import { colors, fonts, TAB_BAR_HEIGHT } from '../../theme';

/**
 * The floating tab bar — identical to the website on a phone:
 * deep-green glossy pill, cream icons, the active one in gold.
 * Only for signed-in users: if the user logs out, we send them to Sign in.
 */
const TABS: { name: string; title: string; icon: IconName }[] = [
  { name: 'home', title: 'Home', icon: 'home' },
  { name: 'guide', title: 'Guide', icon: 'book' },
  { name: 'wardrobe', title: 'Wardrobe', icon: 'hanger' },
  { name: 'stylist', title: 'Stylist', icon: 'sparkle' },
  { name: 'account', title: 'Account', icon: 'user' },
];

export default function TabsLayout() {
  const { user, loading } = useAuth();
  const insets = useSafeAreaInsets();

  if (!loading && !user) return <Redirect href="/login" />;

  return (
    <Tabs
      screenOptions={{
        headerShown: false,
        sceneStyle: { backgroundColor: colors.bg },
        tabBarHideOnKeyboard: true,
        tabBarActiveTintColor: colors.goldLight,
        tabBarInactiveTintColor: 'rgba(244,238,228,0.58)',
        tabBarLabelStyle: { fontFamily: fonts.sansMedium, fontSize: 10.5, letterSpacing: 0.4 },
        tabBarItemStyle: { paddingTop: 8 },
        tabBarStyle: {
          position: 'absolute',
          left: 12,
          right: 12,
          bottom: Math.max(insets.bottom, 10),
          height: TAB_BAR_HEIGHT,
          paddingBottom: 8,
          borderRadius: 24,
          borderTopWidth: 0,
          backgroundColor: 'transparent',
          elevation: 12,
          shadowColor: '#140e06',
          shadowOpacity: 0.35,
          shadowRadius: 18,
          shadowOffset: { width: 0, height: 10 },
        },
        tabBarBackground: () => (
          <LinearGradient
            colors={['rgba(40,66,46,0.98)', 'rgba(19,33,24,0.99)']}
            style={[StyleSheet.absoluteFill, styles.barBg]}
          />
        ),
      }}
    >
      {TABS.map((t) => (
        <Tabs.Screen
          key={t.name}
          name={t.name}
          options={{ title: t.title, tabBarIcon: ({ color }) => <Icon name={t.icon} size={23} color={color} /> }}
        />
      ))}
    </Tabs>
  );
}

const styles = StyleSheet.create({
  barBg: {
    borderRadius: 24,
    borderTopWidth: 1,
    borderTopColor: 'rgba(255,255,255,0.14)',
  },
});
