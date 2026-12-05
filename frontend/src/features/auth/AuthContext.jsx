import { createContext, useCallback, useContext, useEffect, useMemo, useState } from "react";
import { useQueryClient } from "@tanstack/react-query";
import { authApi } from "../../api/authApi";
import { tokenStore } from "../../api/tokenStore";
import { trackingApi } from "../../api/trackingApi";

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [session, setSession] = useState(tokenStore.get());
  const queryClient = useQueryClient();

  useEffect(() => tokenStore.subscribe(setSession), []);

  const login = useCallback(async (credentials) => {
    const data = await authApi.login(credentials);
    tokenStore.set(data);
    // CRM: gắn lịch sử xem lúc chưa đăng nhập vào tài khoản (chỉ customer; không chờ, lỗi bỏ qua).
    if (data.user?.role === "CUSTOMER") trackingApi.identify();
    queryClient.invalidateQueries();
    return data.user;
  }, [queryClient]);

  const register = useCallback(async (payload) => {
    await authApi.register(payload);
    return login({ email: payload.email, password: payload.password });
  }, [login]);

  const logout = useCallback(async () => {
    const refreshToken = tokenStore.get()?.refreshToken;
    try {
      if (refreshToken) await authApi.logout(refreshToken);
    } catch {
      /* đăng xuất phía client vẫn tiếp tục */
    } finally {
      tokenStore.clear();
      queryClient.clear();
    }
  }, [queryClient]);

  const value = useMemo(() => {
    const user = session?.user || null;
    return {
      user,
      isAuthenticated: !!user,
      isStaff: user?.role === "STAFF" || user?.role === "OWNER",
      isOwner: user?.role === "OWNER",
      login,
      register,
      logout,
    };
  }, [session, login, register, logout]);

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export const useAuth = () => useContext(AuthContext);
