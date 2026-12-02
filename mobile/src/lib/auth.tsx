import * as SecureStore from 'expo-secure-store';
import { createContext, useCallback, useContext, useEffect, useMemo, useState, type ReactNode } from 'react';

import { api, ApiError, setAuthToken, setUnauthorizedHandler } from './api';
import type { AuthResponse, User } from './types';

/**
 * Login state for the whole app.
 *
 * How it works:
 * 1. On login/register the backend returns { token, user }.
 * 2. We keep the token in SecureStore (the phone's encrypted keychain/keystore),
 *    so the user stays signed in after closing the app — like localStorage on the website, but encrypted.
 * 3. When the app starts we read the token back and ask the backend "who am I?" (/api/users/me).
 *    If the backend says 401 (token expired / invalid), we log out.
 */

const TOKEN_KEY = 'retrofit.token';
const USER_KEY = 'retrofit.user';

type AuthContextValue = {
  user: User | null;
  token: string | null;
  loading: boolean;
  login: (email: string, password: string) => Promise<void>;
  register: (username: string, email: string, password: string) => Promise<void>;
  logout: () => Promise<void>;
  refreshUser: () => Promise<void>;
};

const AuthContext = createContext<AuthContextValue | null>(null);

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<User | null>(null);
  const [token, setToken] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);

  const clearSession = useCallback(async () => {
    setAuthToken(null);
    setToken(null);
    setUser(null);
    await Promise.all([SecureStore.deleteItemAsync(TOKEN_KEY), SecureStore.deleteItemAsync(USER_KEY)]);
  }, []);

  const saveSession = useCallback(async ({ token, user: nextUser }: AuthResponse) => {
    setAuthToken(token);
    setToken(token);
    setUser(nextUser);
    await SecureStore.setItemAsync(TOKEN_KEY, token);
    await SecureStore.setItemAsync(USER_KEY, JSON.stringify(nextUser));
  }, []);

  // Runs once when the app opens: restore the saved session.
  useEffect(() => {
    setUnauthorizedHandler(() => {
      void clearSession();
    });

    (async () => {
      try {
        const saved = await SecureStore.getItemAsync(TOKEN_KEY);
        if (!saved) return;
        setAuthToken(saved);
        setToken(saved);

        const cached = await SecureStore.getItemAsync(USER_KEY);
        if (cached) setUser(JSON.parse(cached));

        try {
          const me = await api<User>('/api/users/me');
          setUser(me);
          await SecureStore.setItemAsync(USER_KEY, JSON.stringify(me));
        } catch (e) {
          // Offline? Keep the cached user. Token rejected? Sign out.
          if (e instanceof ApiError && (e.status === 401 || e.status === 403)) await clearSession();
        }
      } finally {
        setLoading(false);
      }
    })();

    return () => setUnauthorizedHandler(null);
  }, [clearSession]);

  const login = useCallback(
    async (email: string, password: string) => {
      const res = await api<AuthResponse>('/api/auth/login', {
        method: 'POST',
        body: { email: email.trim(), password },
        auth: false,
      });
      await saveSession(res);
    },
    [saveSession],
  );

  const register = useCallback(
    async (username: string, email: string, password: string) => {
      const res = await api<AuthResponse>('/api/auth/register', {
        method: 'POST',
        body: { username: username.trim(), email: email.trim(), password },
        auth: false,
      });
      await saveSession(res);
    },
    [saveSession],
  );

  const refreshUser = useCallback(async () => {
    const me = await api<User>('/api/users/me');
    setUser(me);
    await SecureStore.setItemAsync(USER_KEY, JSON.stringify(me));
  }, []);

  const value = useMemo(
    () => ({ user, token, loading, login, register, logout: clearSession, refreshUser }),
    [user, token, loading, login, register, clearSession, refreshUser],
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth must be used inside <AuthProvider>');
  return ctx;
}
