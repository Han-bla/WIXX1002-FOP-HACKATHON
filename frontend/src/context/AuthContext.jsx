import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react';
import { loginRequest, logoutRequest, meRequest, registerRequest } from '../api/auth.js';
import { readStoredAuth, writeStoredAuth } from '../api/client.js';

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [auth, setAuth] = useState(() => readStoredAuth());
  const [initialising, setInitialising] = useState(() => Boolean(readStoredAuth()?.token));

  // Confirm a remembered token with GET /api/auth/me. Tokens live in server
  // memory, so a backend restart correctly logs the browser out here.
  useEffect(() => {
    if (!auth?.token) {
      setInitialising(false);
      return undefined;
    }

    let cancelled = false;
    meRequest()
      .then((user) => {
        if (cancelled) return;
        const next = { ...auth, user };
        setAuth(next);
        writeStoredAuth(next);
      })
      .catch(() => {
        if (cancelled) return;
        setAuth(null);
        writeStoredAuth(null);
      })
      .finally(() => {
        if (!cancelled) setInitialising(false);
      });

    return () => {
      cancelled = true;
    };
    // Run once on app start with the stored token.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  // Any 401 from the API clears the local session immediately.
  useEffect(() => {
    const handleUnauthorized = () => {
      setAuth(null);
      writeStoredAuth(null);
    };
    window.addEventListener('campus:unauthorized', handleUnauthorized);
    return () => window.removeEventListener('campus:unauthorized', handleUnauthorized);
  }, []);

  const login = useCallback(async (identifier, password) => {
    const response = await loginRequest(identifier, password);
    const next = {
      token: response.token,
      user: response.user,
      expiresAt: response.expiresAt,
    };
    writeStoredAuth(next);
    setAuth(next);
    return response.user;
  }, []);

  const register = useCallback(async (payload) => {
    const response = await registerRequest(payload);
    const next = {
      token: response.token,
      user: response.user,
      expiresAt: response.expiresAt,
    };
    writeStoredAuth(next);
    setAuth(next);
    return response.user;
  }, []);

  const logout = useCallback(async () => {
    try {
      await logoutRequest();
    } catch {
      // The local session is cleared even if the server cannot be reached.
    } finally {
      writeStoredAuth(null);
      setAuth(null);
    }
  }, []);

  const value = useMemo(
    () => ({
      user: auth?.user || null,
      token: auth?.token || null,
      expiresAt: auth?.expiresAt || null,
      initialising,
      isAuthenticated: Boolean(auth?.token && auth?.user),
      isStudent: auth?.user?.role === 'STUDENT',
      isVendor: auth?.user?.role === 'VENDOR',
      login,
      register,
      logout,
    }),
    [auth, initialising, login, register, logout],
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth() {
  const context = useContext(AuthContext);
  if (!context) {
    throw new Error('useAuth must be used inside AuthProvider.');
  }
  return context;
}
