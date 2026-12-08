import React, { createContext, useCallback, useContext, useEffect, useState } from 'react';
import { authApi, LoginPayload, RegisterPayload } from '../api/authApi';
import {
  clearStoredAuth,
  getStoredToken,
  getStoredUserRaw,
  setStoredAuth
} from '../api/client';
import { userApi } from '../api/userApi';
import { User } from '../types';

interface AuthContextValue {
  user: User | null;
  token: string | null;
  loading: boolean;
  sessionExpired: boolean;
  clearSessionExpired: () => void;
  login: (payload: LoginPayload) => Promise<User>;
  register: (payload: RegisterPayload) => Promise<User>;
  logout: () => void;
  refreshProfile: () => Promise<void>;
}

const AuthContext = createContext<AuthContextValue | undefined>(undefined);

function parseStoredUser(): User | null {
  const raw = getStoredUserRaw();
  if (!raw) return null;
  try {
    return JSON.parse(raw) as User;
  } catch {
    return null;
  }
}

export const AuthProvider: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const [user, setUser] = useState<User | null>(() => parseStoredUser());
  const [token, setToken] = useState<string | null>(() => getStoredToken());
  const [loading, setLoading] = useState<boolean>(Boolean(getStoredToken()));
  const [sessionExpired, setSessionExpired] = useState<boolean>(false);

  const logout = useCallback(() => {
    clearStoredAuth();
    setToken(null);
    setUser(null);
  }, []);

  const refreshProfile = useCallback(async () => {
    const activeToken = getStoredToken();
    if (!activeToken) {
      setLoading(false);
      return;
    }
    try {
      const profile = await userApi.getMe();
      setUser(profile);
      setStoredAuth(activeToken, JSON.stringify(profile));
    } catch {
      clearStoredAuth();
      setToken(null);
      setUser(null);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    refreshProfile();
  }, [refreshProfile]);

  useEffect(() => {
    const onAuthExpired = () => {
      setToken(null);
      setUser(null);
      setSessionExpired(true);
    };
    window.addEventListener('incicop:auth-expired', onAuthExpired);
    return () => window.removeEventListener('incicop:auth-expired', onAuthExpired);
  }, []);

  const login = useCallback(async (payload: LoginPayload): Promise<User> => {
    const response = await authApi.login(payload);
    setStoredAuth(response.accessToken, JSON.stringify(response.user));
    setToken(response.accessToken);
    setUser(response.user);
    setSessionExpired(false);
    return response.user;
  }, []);

  const register = useCallback(async (payload: RegisterPayload): Promise<User> => {
    const response = await authApi.register(payload);
    setStoredAuth(response.accessToken, JSON.stringify(response.user));
    setToken(response.accessToken);
    setUser(response.user);
    setSessionExpired(false);
    return response.user;
  }, []);

  const clearSessionExpired = useCallback(() => setSessionExpired(false), []);

  return (
    <AuthContext.Provider
      value={{
        user,
        token,
        loading,
        sessionExpired,
        clearSessionExpired,
        login,
        register,
        logout,
        refreshProfile
      }}
    >
      {children}
    </AuthContext.Provider>
  );
};

export function useAuth(): AuthContextValue {
  const ctx = useContext(AuthContext);
  if (!ctx) {
    throw new Error('useAuth must be used inside AuthProvider');
  }
  return ctx;
}
