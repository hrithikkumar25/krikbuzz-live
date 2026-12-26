import React, { createContext, useContext, useState, useEffect } from 'react';
import api from '../api/client';

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [token, setToken] = useState(() => localStorage.getItem('kb_token'));
  const [user, setUser] = useState(() => {
    const raw = localStorage.getItem('kb_user');
    try {
      return raw ? JSON.parse(raw) : null;
    } catch {
      return null;
    }
  });

  useEffect(() => {
    if (!token) return;
    api.get('/users/me')
      .then((res) => {
        setUser(res.data);
        localStorage.setItem('kb_user', JSON.stringify(res.data));
      })
      .catch(() => {
        logout();
      });
  }, [token]);

  const saveSession = (newToken, newUser) => {
    localStorage.setItem('kb_token', newToken);
    localStorage.setItem('kb_user', JSON.stringify(newUser));
    setToken(newToken);
    setUser(newUser);
  };

  const login = async (email, password) => {
    const res = await api.post('/auth/login', { email, password });
    saveSession(res.data.token, res.data.user);
    return res.data.user;
  };

  const signup = async (name, email, password) => {
    const res = await api.post('/auth/signup', { name, email, password });
    saveSession(res.data.token, res.data.user);
    return res.data.user;
  };

  const requestOtp = async (email) => {
    const res = await api.post('/auth/otp/request', { email });
    return res.data;
  };

  const verifyOtp = async (email, otp, name) => {
    const res = await api.post('/auth/otp/verify', { email, otp, name });
    saveSession(res.data.token, res.data.user);
    return res.data.user;
  };

  const loginWithGoogle = async (idToken) => {
    const res = await api.post('/auth/google', { idToken });
    saveSession(res.data.token, res.data.user);
    return res.data.user;
  };

  const logout = () => {
    api.post('/auth/logout').catch(() => {});
    localStorage.removeItem('kb_token');
    localStorage.removeItem('kb_user');
    setToken(null);
    setUser(null);
  };

  return (
    <AuthContext.Provider
      value={{
        token,
        user,
        isAuthenticated: Boolean(token && user),
        isAdmin: user?.role === 'ADMIN',
        login,
        signup,
        requestOtp,
        verifyOtp,
        loginWithGoogle,
        logout,
      }}
    >
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  return useContext(AuthContext);
}
