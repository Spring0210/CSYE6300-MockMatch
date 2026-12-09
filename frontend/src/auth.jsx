import { createContext, useCallback, useContext, useEffect, useState } from 'react';
import { api, getToken, setToken } from './api.js';

// Holds the current user and token-backed session; consumed via useAuth() throughout the app.
const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null);
  // Starts in a loading state only when a token is already stored, so a fresh visitor
  // doesn't see a loading flash before landing on /login.
  const [loading, setLoading] = useState(Boolean(getToken()));

  // Re-validates the stored token against the backend; clears it on any failure (expired/invalid).
  const refresh = useCallback(async () => {
    if (!getToken()) {
      setUser(null);
      setLoading(false);
      return;
    }
    try {
      setUser(await api.me());
    } catch {
      setToken(null);
      setUser(null);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    refresh();
    // The api client dispatches this event on any 401 response, so the whole app can
    // react to an expired/revoked token without each call site handling it.
    const onUnauthorized = () => {
      setToken(null);
      setUser(null);
    };
    window.addEventListener('mockmatch:unauthorized', onUnauthorized);
    return () => window.removeEventListener('mockmatch:unauthorized', onUnauthorized);
  }, [refresh]);

  const login = async (email, password) => {
    const res = await api.login(email, password);
    setToken(res.token);
    setUser(res.user);
    return res.user;
  };

  const register = async (payload) => {
    const res = await api.register(payload);
    setToken(res.token);
    setUser(res.user);
    return res.user;
  };

  const logout = async () => {
    try {
      await api.logout();
    } catch {
      /* ignore */
    }
    setToken(null);
    setUser(null);
  };

  return (
    <AuthContext.Provider value={{ user, setUser, loading, login, register, logout, refresh }}>
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  return useContext(AuthContext);
}
