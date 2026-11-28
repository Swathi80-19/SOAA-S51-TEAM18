import { createContext, useCallback, useContext, useEffect, useState } from 'react';
import { authApi, getApiError } from '../api';

const AuthContext = createContext(null);
const publicProfile = ({ id, name, email, contact, role }) => ({ id, name, email, contact, role });

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null);
  const [initializing, setInitializing] = useState(() => Boolean(localStorage.getItem('sf_token')));
  const [loading, setLoading] = useState(false);

  const logout = useCallback(() => {
    localStorage.removeItem('sf_token');
    localStorage.removeItem('sf_user');
    setUser(null);
  }, []);

  useEffect(() => {
    let active = true;
    const token = localStorage.getItem('sf_token');
    if (token) {
      authApi.profile().then(({ data }) => {
        if (active) setUser(publicProfile(data));
      }).catch(() => {
        if (active) logout();
      }).finally(() => {
        if (active) setInitializing(false);
      });
    } else {
      localStorage.removeItem('sf_user');
    }
    const onStorage = (event) => { if (event.key === 'sf_token' && !event.newValue) logout(); };
    window.addEventListener('sf:session-expired', logout);
    window.addEventListener('storage', onStorage);
    return () => {
      active = false;
      window.removeEventListener('sf:session-expired', logout);
      window.removeEventListener('storage', onStorage);
    };
  }, [logout]);

  const login = async (email, password) => {
    setLoading(true);
    try {
      const { data } = await authApi.login({ email: email.trim(), password });
      if (!data.token) throw new Error('The server did not return a sign-in token.');
      const profile = await authApi.profile({ headers: { Authorization: `Bearer ${data.token}` } });
      localStorage.setItem('sf_token', data.token);
      setUser(publicProfile(profile.data));
      return { success: true, user: publicProfile(profile.data) };
    } catch (error) {
      return { success: false, message: getApiError(error, 'Sign in failed.') };
    } finally {
      setLoading(false);
    }
  };

  const register = async (data) => {
    setLoading(true);
    try {
      await authApi.register({ ...data, name: data.name.trim(), email: data.email.trim(), contact: data.contact.trim() });
      return { success: true };
    } catch (error) {
      return { success: false, message: getApiError(error, 'Registration failed.') };
    } finally {
      setLoading(false);
    }
  };

  return <AuthContext.Provider value={{ user, login, register, logout, loading, initializing }}>{children}</AuthContext.Provider>;
}

// oxlint-disable-next-line react/only-export-components -- Context and hook intentionally share this module.
export const useAuth = () => useContext(AuthContext);
