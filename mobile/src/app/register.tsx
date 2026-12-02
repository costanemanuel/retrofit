import { Redirect, router } from 'expo-router';
import { useRef, useState } from 'react';
import { Pressable, Text, type TextInput } from 'react-native';

import { AuthButton, AuthError, AuthField, AuthShell } from '../components/AuthShell';
import { useAuth } from '../lib/auth';
import { colors, fonts } from '../theme';

/** Create an account → POST /api/auth/register → signed in straight away. */
export default function RegisterScreen() {
  const { user, register } = useAuth();
  const [username, setUsername] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const emailRef = useRef<TextInput>(null);
  const passwordRef = useRef<TextInput>(null);

  if (user) return <Redirect href="/home" />;

  async function submit() {
    setError(null);
    if (!username.trim() || !email.trim() || !password) return setError('Fill in all three fields.');
    if (password.length < 8) return setError('Use at least 8 characters for the password.');
    setBusy(true);
    try {
      await register(username, email, password);
    } catch (e: any) {
      setError(e?.message ?? 'Could not create the account.');
    } finally {
      setBusy(false);
    }
  }

  return (
    <AuthShell
      eyebrow="JOIN THE ATELIER"
      title="Create account."
      subtitle="Catalogue your wardrobe and get outfits built from what you already own."
      footer={
        <Pressable hitSlop={10} onPress={() => (router.canGoBack() ? router.back() : router.replace('/login'))}>
          <Text style={{ textAlign: 'center', fontFamily: fonts.sans, color: colors.muted, fontSize: 14.5 }}>
            Already have an account? <Text style={{ fontFamily: fonts.sansSemi, color: colors.ink }}>Sign in</Text>
          </Text>
        </Pressable>
      }
    >
      <AuthError>{error}</AuthError>
      <AuthField
        label="NAME"
        value={username}
        onChangeText={setUsername}
        placeholder="Your name"
        autoComplete="name"
        returnKeyType="next"
        onSubmitEditing={() => emailRef.current?.focus()}
        submitBehavior="submit"
      />
      <AuthField
        ref={emailRef}
        label="EMAIL"
        value={email}
        onChangeText={setEmail}
        placeholder="you@example.com"
        autoCapitalize="none"
        autoComplete="email"
        keyboardType="email-address"
        returnKeyType="next"
        onSubmitEditing={() => passwordRef.current?.focus()}
        submitBehavior="submit"
      />
      <AuthField
        ref={passwordRef}
        label="PASSWORD"
        value={password}
        onChangeText={setPassword}
        placeholder="At least 8 characters"
        secureTextEntry
        autoComplete="new-password"
        returnKeyType="go"
        onSubmitEditing={submit}
      />
      <AuthButton title="Create account" onPress={submit} loading={busy} />
    </AuthShell>
  );
}
