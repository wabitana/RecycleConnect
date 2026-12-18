import React, { createContext, useCallback, useContext, useEffect, useState } from 'react';
import { authApi } from '../api/services';
import type { User } from '../types';

interface AuthContextValue {
  user: User | null;
  loading: boolean;
  login: (email: string, password: string) => Promise<User>;
  verifyTwoFactor: (challengeToken: string, code: string) => Promise<User>;
  register: (payload: Record<string, unknown>) => Promise<User>;
  logout: () => Promise<void>;
  refreshUser: () => Promise<void>;
}

const AuthContext = createContext<AuthContextValue | undefined>(undefined);

export const AuthProvider: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const [user, setUser] = useState<User | null>(null);
  const [loading, setLoading] = useState(true);

  const refreshUser = useCallback(async () => {
    try {
      const me = await authApi.me();
      setUser(me);
    } catch {
      setUser(null);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    refreshUser();
  }, [refreshUser]);

  const login = async (email: string, password: string) => {
    const loggedIn = await authApi.login(email, password);
    if (!loggedIn.twoFactorRequired) {
      setUser(loggedIn);
    }
    return loggedIn;
  };

  const verifyTwoFactor = async (challengeToken: string, code: string) => {
    const verified = await authApi.verifyTwoFactor(challengeToken, code);
    setUser(verified);
    return verified;
  };

  const register = async (payload: Record<string, unknown>) => {
    const created = await authApi.register(payload);
    setUser(created);
    return created;
  };

  const logout = async () => {
    try {
      await authApi.logout();
    } finally {
      setUser(null);
    }
  };

  return (
    <AuthContext.Provider value={{ user, loading, login, verifyTwoFactor, register, logout, refreshUser }}>
      {children}
    </AuthContext.Provider>
  );
};

export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) {
    throw new Error('useAuth must be used inside AuthProvider');
  }
  return ctx;
}
