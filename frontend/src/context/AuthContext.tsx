import React, { createContext, useContext, useState, useEffect, useCallback } from 'react';
import { User, Policy, Beneficiary } from '../types';
import {
  apiRequest,
  DATA_UPDATED_EVENT,
  DATA_UPDATED_STORAGE_KEY,
  PortalRole,
  getPortalRole,
  getSessionKeys,
  savePortalSession,
  clearPortalSession,
} from '../api';

interface AuthContextType {
  user: User | null;
  token: string | null;
  policies: Policy[];
  isLoadingPolicies: boolean;
  login: (email: string, password: string) => Promise<{ success: boolean; error?: string }>;
  signup: (userData: {
    email: string;
    password: string;
    firstName: string;
    lastName: string;
    dateOfBirth: string;
    phone: string;
    aadharNumber: string;
  }) => Promise<{ success: boolean; error?: string }>;
  adminLogin: (email: string, password: string, role?: 'ADMIN' | 'OPERATIONS') => Promise<{ success: boolean; error?: string }>;
  adminSignup: (adminData: {
    name?: string;
    firstName?: string;
    lastName?: string;
    email: string;
    phone?: string;
    password: string;
    role?: 'ADMIN' | 'OPERATIONS';
  }) => Promise<{ success: boolean; error?: string }>;
  logout: () => void;
  refreshPolicies: () => Promise<void>;
  updatePolicy: (policyId: string, updateData: {
    coverAmount?: number;
    addressLine1?: string;
    addressLine2?: string | null;
    city?: string;
    state?: string;
    zipCode?: string;
    beneficiaries?: Beneficiary[];
  }) => Promise<{ success: boolean; error?: string }>;
  cancelPolicy: (policyId: string) => Promise<{ success: boolean; error?: string }>;
}

const AuthContext = createContext<AuthContextType | undefined>(undefined);

const getInitialSession = () => {
  const role = getPortalRole();
  const keys = getSessionKeys(role);
  const savedUser = localStorage.getItem(keys.user);
  const savedToken = localStorage.getItem(keys.token);

  if (savedUser && savedToken) {
    try {
      return { role, user: JSON.parse(savedUser) as User, token: savedToken };
    } catch {
      localStorage.removeItem(keys.user);
      localStorage.removeItem(keys.token);
    }
  }

  // One-time compatibility fallback for sessions created before role-scoped
  // storage was introduced. Only migrate it when its role matches this portal.
  const legacyUser = localStorage.getItem('insureflow_user');
  const legacyToken = localStorage.getItem('insureflow_token');
  if (legacyUser && legacyToken) {
    try {
      const user = JSON.parse(legacyUser) as User;
      if (user.role === role) {
        savePortalSession(role, legacyToken, user);
        return { role, user, token: legacyToken };
      }
    } catch {
      // Ignore malformed legacy session data and start signed out.
    }
  }

  return { role, user: null, token: null };
};

export const AuthProvider: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const initialSession = getInitialSession();
  const [sessionRole] = useState<PortalRole>(initialSession.role);
  const [user, setUser] = useState<User | null>(initialSession.user);
  const [token, setToken] = useState<string | null>(initialSession.token);

  const [policies, setPolicies] = useState<Policy[]>([]);
  const [isLoadingPolicies, setIsLoadingPolicies] = useState<boolean>(false);

  useEffect(() => {
    if (user) {
      const role: PortalRole = user.role === 'CUSTOMER'
        ? 'CUSTOMER'
        : user.role === 'OPERATIONS'
          ? 'OPERATIONS'
          : 'ADMIN';
      const keys = getSessionKeys(role);
      localStorage.setItem(keys.user, JSON.stringify(user));
    }
  }, [user]);

  useEffect(() => {
    if (token) {
      const role: PortalRole = user?.role === 'CUSTOMER'
        ? 'CUSTOMER'
        : user?.role === 'OPERATIONS'
          ? 'OPERATIONS'
          : 'ADMIN';
      localStorage.setItem(getSessionKeys(role).token, token);
    }
  }, [token, user?.role]);

  // Load real policies for authenticated customer from PostgreSQL
  const refreshPolicies = useCallback(async () => {
    if (!token) {
      setPolicies([]);
      return;
    }
    setIsLoadingPolicies(true);
    try {
      const data = await apiRequest<Policy[]>('/policies');
      setPolicies(data);
    } catch (err) {
      console.error('Failed to load policies from database:', err);
      setPolicies([]);
    } finally {
      setIsLoadingPolicies(false);
    }
  }, [token]);

  useEffect(() => {
    if (token) {
      refreshPolicies();
    } else {
      setPolicies([]);
    }
  }, [token, refreshPolicies]);

  // Keep customer data current when another screen/tab changes a policy or enrollment.
  useEffect(() => {
    if (!token || user?.role !== 'CUSTOMER') return;
    const refresh = () => { void refreshPolicies(); };
    window.addEventListener('focus', refresh);
    window.addEventListener(DATA_UPDATED_EVENT, refresh);
    const handleStorage = (event: StorageEvent) => {
      if (event.key === DATA_UPDATED_STORAGE_KEY) refresh();
    };
    window.addEventListener('storage', handleStorage);
    return () => {
      window.removeEventListener('focus', refresh);
      window.removeEventListener(DATA_UPDATED_EVENT, refresh);
      window.removeEventListener('storage', handleStorage);
    };
  }, [token, user?.role, refreshPolicies]);

  // Customer Login (Strictly verifies against PostgreSQL)
  const login = async (email: string, password: string): Promise<{ success: boolean; error?: string }> => {
    try {
      const res = await apiRequest<{ token: string; user: User }>('/auth/login', {
        method: 'POST',
        body: JSON.stringify({ email, password })
      });

      savePortalSession('CUSTOMER', res.token, res.user);
      setUser(res.user);
      setToken(res.token);
      return { success: true };
    } catch (err: unknown) {
      const errorMessage = err instanceof Error ? err.message : 'Login failed. Please verify credentials.';
      return { success: false, error: errorMessage };
    }
  };

  // Customer Signup (Writes directly to PostgreSQL)
  const signup = async (userData: {
    email: string;
    password: string;
    firstName: string;
    lastName: string;
    dateOfBirth: string;
    phone: string;
    aadharNumber: string;
  }): Promise<{ success: boolean; error?: string }> => {
    try {
      const res = await apiRequest<{ token: string; user: User }>('/auth/register', {
        method: 'POST',
        body: JSON.stringify(userData)
      });

      savePortalSession('CUSTOMER', res.token, res.user);
      setUser(res.user);
      setToken(res.token);
      return { success: true };
    } catch (err: unknown) {
      const errorMessage = err instanceof Error ? err.message : 'Registration failed.';
      return { success: false, error: errorMessage };
    }
  };

  // Admin / Operator Login
  const adminLogin = async (email: string, password: string, role?: 'ADMIN' | 'OPERATIONS'): Promise<{ success: boolean; error?: string }> => {
    try {
      const res = await apiRequest<{ token: string; user: User }>('/auth/admin/login', {
        method: 'POST',
        body: JSON.stringify({ email, password, role })
      });

      const portalRole: PortalRole = res.user.role === 'OPERATIONS' ? 'OPERATIONS' : 'ADMIN';
      savePortalSession(portalRole, res.token, res.user);
      setUser(res.user);
      setToken(res.token);
      return { success: true };
    } catch (err: unknown) {
      const errorMessage = err instanceof Error ? err.message : 'Sign in failed. Please verify credentials.';
      return { success: false, error: errorMessage };
    }
  };

  // Admin / Operator Signup
  const adminSignup = async (adminData: {
    name?: string;
    firstName?: string;
    lastName?: string;
    email: string;
    phone?: string;
    password: string;
    role?: 'ADMIN' | 'OPERATIONS';
  }): Promise<{ success: boolean; error?: string }> => {
    try {
      const res = await apiRequest<{ token: string; user: User }>('/auth/admin/register', {
        method: 'POST',
        body: JSON.stringify(adminData)
      });

      const role: PortalRole = res.user.role === 'OPERATIONS' ? 'OPERATIONS' : 'ADMIN';
      savePortalSession(role, res.token, res.user);
      setUser(res.user);
      setToken(res.token);
      return { success: true };
    } catch (err: unknown) {
      const errorMessage = err instanceof Error ? err.message : 'Registration failed.';
      return { success: false, error: errorMessage };
    }
  };

  const logout = () => {
    setUser(null);
    setToken(null);
    setPolicies([]);
    clearPortalSession(sessionRole);
  };

  const updatePolicy = async (policyId: string, updateData: {
    coverAmount?: number;
    addressLine1?: string;
    addressLine2?: string | null;
    city?: string;
    state?: string;
    zipCode?: string;
    beneficiaries?: Beneficiary[];
  }): Promise<{ success: boolean; error?: string }> => {
    try {
      await apiRequest(`/policies/${policyId}`, {
        method: 'PUT',
        body: JSON.stringify(updateData)
      });
      await refreshPolicies();
      return { success: true };
    } catch (err: unknown) {
      const errorMessage = err instanceof Error ? err.message : 'Failed to update policy.';
      return { success: false, error: errorMessage };
    }
  };

  const cancelPolicy = async (policyId: string): Promise<{ success: boolean; error?: string }> => {
    try {
      await apiRequest(`/policies/${policyId}`, { method: 'DELETE' });
      await refreshPolicies();
      return { success: true };
    } catch (err: unknown) {
      const errorMessage = err instanceof Error ? err.message : 'Failed to cancel policy.';
      return { success: false, error: errorMessage };
    }
  };

  return (
    <AuthContext.Provider value={{
      user,
      token,
      policies,
      isLoadingPolicies,
      login,
      signup,
      adminLogin,
      adminSignup,
      logout,
      refreshPolicies,
      updatePolicy,
      cancelPolicy
    }}>
      {children}
    </AuthContext.Provider>
  );
};

export const useAuth = () => {
  const context = useContext(AuthContext);
  if (!context) {
    throw new Error('useAuth must be used within an AuthProvider');
  }
  return context;
};
