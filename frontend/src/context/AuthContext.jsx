import { createContext, useCallback, useContext, useRef, useState } from 'react';
const AuthContext = createContext(null);
const readSession = () => { try { return JSON.parse(sessionStorage.getItem('smartpc-auth') || 'null'); } catch { return null; } };
export function AuthProvider({ children }) {
  const [auth, setAuth] = useState(readSession);
  const authRef = useRef(auth);
  const refreshRef = useRef(null);
  const save = useCallback(value => { authRef.current = value; setAuth(value); if (value) sessionStorage.setItem('smartpc-auth', JSON.stringify(value)); else sessionStorage.removeItem('smartpc-auth'); }, []);
  const request = useCallback(async (path, options = {}, retry = true) => {
    const headers = new Headers(options.headers || {});
    if (options.body) headers.set('Content-Type', 'application/json');
    if (authRef.current?.accessToken) headers.set('Authorization', `Bearer ${authRef.current.accessToken}`);
    const response = await fetch(`/api/v1${path}`, { ...options, headers });
    if (response.status === 401 && retry && authRef.current?.refreshToken && !path.startsWith('/auth/')) {
      if (!refreshRef.current) {
        const refreshToken = authRef.current.refreshToken;
        refreshRef.current = fetch('/api/v1/auth/refresh', { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ refreshToken }) })
          .then(async r => { if (!r.ok) throw new Error('Phiên đăng nhập đã hết hạn.'); return r.json(); })
          .then(value => { save(value); return value; }).finally(() => { refreshRef.current = null; });
      }
      try { await refreshRef.current; return request(path, options, false); } catch (err) { save(null); throw err; }
    }
    const data = response.status === 204 ? null : await response.json().catch(() => null);
    if (!response.ok) throw new Error(data?.message || data?.detail || `Yêu cầu không thành công (${response.status}).`);
    return data;
  }, [save]);
  const login = async (email, password) => { const data = await request('/auth/login', { method: 'POST', body: JSON.stringify({ email, password }) }, false); save(data); return data.user; };
  const register = (fullName, email, password) => request('/auth/register', { method: 'POST', body: JSON.stringify({ fullName, email, password }) }, false);
  const logout = async () => { const token = authRef.current?.refreshToken; try { if (token) await request('/auth/logout', { method: 'POST', body: JSON.stringify({ refreshToken: token }) }, false); } finally { save(null); } };
  const signupUser = async (email, password, fullName) => { await register(fullName, email, password); return { message: 'Đăng ký thành công. Bạn có thể đăng nhập.' }; };
  return <AuthContext.Provider value={{ auth, request, login, loginUser: login, register, signupUser, logout }}>{children}</AuthContext.Provider>;
}
export const useAuth = () => useContext(AuthContext);
