import { createContext, useContext, useState, useEffect, useCallback } from 'react';
import { authApi } from '../services/authApi';

/**
 * Auth context — manages JWT and user state across the app.
 *
 * The token is persisted in localStorage so the session survives page
 * refreshes. On mount, if a token exists, the user profile is fetched from
 * /api/auth/me to restore the session (FR-AUTH-07).
 */
const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [token, setToken] = useState(() => localStorage.getItem('hiresphere_token'));
  const [user, setUser] = useState(() => {
    const stored = localStorage.getItem('hiresphere_user');
    return stored ? JSON.parse(stored) : null;
  });
  const [loading, setLoading] = useState(true);

  // Restore session on mount if a token exists
  useEffect(() => {
    const savedToken = localStorage.getItem('hiresphere_token');
    if (!savedToken) {
      setLoading(false);
      return;
    }

    authApi
      .getMe()
      .then((profile) => {
        setUser(profile);
        localStorage.setItem('hiresphere_user', JSON.stringify(profile));
      })
      .catch(() => {
        // Token is invalid or expired — clear it
        localStorage.removeItem('hiresphere_token');
        localStorage.removeItem('hiresphere_user');
        setToken(null);
        setUser(null);
      })
      .finally(() => setLoading(false));
  }, []);

  /** Called after successful login or registration. */
  const handleAuth = useCallback((authResponse) => {
    const { token: newToken, role, email, userId, fullName, companyName, verificationStatus } = authResponse;
    localStorage.setItem('hiresphere_token', newToken);
    setToken(newToken);

    const userObj = { userId, email, role, fullName, companyName, verificationStatus };
    setUser(userObj);
    localStorage.setItem('hiresphere_user', JSON.stringify(userObj));

    return authResponse;
  }, []);

  const login = useCallback(
    async (credentials) => {
      const res = await authApi.login(credentials);
      return handleAuth(res);
    },
    [handleAuth],
  );

  const registerStudent = useCallback(
    async (data) => {
      const res = await authApi.registerStudent(data);
      return handleAuth(res);
    },
    [handleAuth],
  );

  const registerCompany = useCallback(
    async (data) => {
      const res = await authApi.registerCompany(data);
      return handleAuth(res);
    },
    [handleAuth],
  );

  const logout = useCallback(() => {
    localStorage.removeItem('hiresphere_token');
    localStorage.removeItem('hiresphere_user');
    setToken(null);
    setUser(null);
  }, []);

  const value = {
    token,
    user,
    loading,
    isAuthenticated: !!token,
    role: user?.role || null,
    login,
    registerStudent,
    registerCompany,
    logout,
  };

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

/** Hook to access the auth context. */
export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth must be used within an AuthProvider');
  return ctx;
}
