import { Link, Redirect } from 'expo-router';
import { useRef, useState } from 'react';
import { Linking, Pressable, Text, type TextInput } from 'react-native';

import { AuthButton, AuthError, AuthField, AuthShell } from '../components/AuthShell';
import { WEB_URL } from '../config';
import { useAuth } from '../lib/auth';
import { colors, fonts } from '../theme';

/** Sign in with email + password → POST /api/auth/login → token saved in SecureStore. */
export default function LoginScreen() {
  const { user, login } = useAuth();
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const passwordRef = useRef<TextInput>(null);

  if (user) return <Redirect href="/home" />;

  async function submit() {
    setError(null);
    if (!email.trim() || !password) return setError('Enter your email and password.');
    setBusy(true);
    try {
      await login(email, password);
      // No navigate() needed: `user` is now set, so this screen re-renders and redirects.
    } catch (e: any) {
      setError(e?.message ?? 'Sign in failed.');
    } finally {
      setBusy(false);
    }
  }

  return (
    <AuthShell
      eyebrow="WELCOME BACK"
      title="Sign in."
      subtitle="Your wardrobe, outfit journal and personal stylist are waiting."
      footer={
        <Link href="/register" asChild>
          <Pressable hitSlop={10}>
            <Text style={{ textAlign: 'center', fontFamily: fonts.sans, color: colors.muted, fontSize: 14.5 }}>
              New to RetroFit? <Text style={{ fontFamily: fonts.sansSemi, color: colors.ink }}>Create an account</Text>
            </Text>
          </Pressable>
        </Link>
      }
    >
      <AuthError>{error}</AuthError>
      <AuthField
        label="EMAIL"
        value={email}
        onChangeText={setEmail}
        placeholder="you@example.com"
        autoCapitalize="none"
        autoComplete="email"
        keyboardType="email-address"
        textContentType="emailAddress"
        returnKeyType="next"
        onSubmitEditing={() => passwordRef.current?.focus()}
        submitBehavior="submit"
      />
      <AuthField
        ref={passwordRef}
        label="PASSWORD"
        value={password}
        onChangeText={setPassword}
        placeholder="••••••••"
        secureTextEntry
        autoComplete="password"
        textContentType="password"
        returnKeyType="go"
        onSubmitEditing={submit}
      />
      {/* Resetarea parolei se face pe site: emailul trimite oricum un link către site */}
      <Pressable onPress={() => Linking.openURL(`${WEB_URL}/forgot-password`)} hitSlop={10} style={{ alignSelf: 'flex-end', marginTop: -8 }}>
        <Text style={{ fontFamily: fonts.sansMedium, fontSize: 13, color: colors.ink }}>Forgot password?</Text>
      </Pressable>
      <AuthButton title="Sign in" onPress={submit} loading={busy} />
    </AuthShell>
  );
}
