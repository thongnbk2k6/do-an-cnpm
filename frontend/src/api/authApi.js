import { http } from "./httpClient";

/** AuthController — /api/v1/auth */
export const authApi = {
  /** -> {accessToken, refreshToken, expiresIn, user:{id, fullName, email, role}} */
  login: ({ email, password }) => http.post("/auth/login", { email, password }, { auth: false }),
  /** -> UserResponse */
  register: ({ fullName, email, password }) => http.post("/auth/register", { fullName, email, password }, { auth: false }),
  logout: (refreshToken) => http.post("/auth/logout", { refreshToken }, { auth: false }),
  /** TODO(backend): chưa có endpoint quên mật khẩu */
  forgotPassword: (email) => http.post("/auth/forgot-password", { email }, { auth: false }),
};
