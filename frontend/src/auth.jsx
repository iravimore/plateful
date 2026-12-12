import { createContext, useContext, useEffect, useState } from 'react';
import { api, tokenStore } from './api.js';

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null);
  const [ready, setReady] = useState(false);

  useEffect(() => {
    const signedOut = () => setUser(null);
    window.addEventListener('plateful:signed-out', signedOut);

    if (!tokenStore.get()) {
      setReady(true);
    } else {
      api
        .get('/api/users/me')
        .then(setUser)
        .catch(() => tokenStore.clear())
        .finally(() => setReady(true));
    }
    return () => window.removeEventListener('plateful:signed-out', signedOut);
  }, []);

  async function login(email, password) {
    const result = await api.post('/api/auth/login', { email, password });
    tokenStore.set(result.token);
    setUser(result.user);
    return result.user;
  }

  async function register(details) {
    const result = await api.post('/api/auth/register', details);
    tokenStore.set(result.token);
    setUser(result.user);
    return result.user;
  }

  function logout() {
    tokenStore.clear();
    setUser(null);
  }

  return <AuthContext.Provider value={{ user, ready, login, register, logout }}>{children}</AuthContext.Provider>;
}

export const useAuth = () => useContext(AuthContext);
