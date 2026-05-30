import { createContext, PropsWithChildren, useContext, useEffect, useMemo, useState } from 'react';
import { login as loginRequest, me as meRequest } from '../api/client';
import { AuthResponse, CurrentUserResponse, LoginRequest } from '../types';

type AuthContextValue = {
  token: string | null;
  user: CurrentUserResponse | null;
  isLoading: boolean;
  login: (payload: LoginRequest) => Promise<void>;
  logout: () => void;
  refreshUser: () => Promise<void>;
};

const AuthContext = createContext<AuthContextValue | null>(null);

export function AuthProvider({ children }: PropsWithChildren) {
  const [token, setToken] = useState<string | null>(() => localStorage.getItem('rf_token'));
  const [user, setUser] = useState<CurrentUserResponse | null>(null);
  const [isLoading, setIsLoading] = useState(true);

  useEffect(() => {
    async function loadUser() {
      if (!token) {
        setUser(null);
        setIsLoading(false);
        return;
      }

      try {
        const current = await meRequest();
        setUser(current);
      } catch {
        // If the token expired or was tampered with, clear it and send the user back to login.
        localStorage.removeItem('rf_token');
        setToken(null);
        setUser(null);
      } finally {
        setIsLoading(false);
      }
    }

    loadUser();
  }, [token]);

  async function login(payload: LoginRequest) {
    const response: AuthResponse = await loginRequest(payload);
    localStorage.setItem('rf_token', response.accessToken);
    setToken(response.accessToken);
    const current = await meRequest();
    setUser(current);
  }

  function logout() {
    localStorage.removeItem('rf_token');
    setToken(null);
    setUser(null);
  }

  async function refreshUser() {
    const current = await meRequest();
    setUser(current);
  }

  const value = useMemo<AuthContextValue>(() => ({
    token,
    user,
    isLoading,
    login,
    logout,
    refreshUser,
  }), [token, user, isLoading]);

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth() {
  const context = useContext(AuthContext);
  if (!context) {
    throw new Error('useAuth must be used inside AuthProvider');
  }
  return context;
}
