import { http } from "./httpClient";

/** Tài khoản người đang đăng nhập (ACC-01~03) — MeController. Sổ địa chỉ chỉ dành cho khách hàng. */
export const accountApi = {
  getProfile: () => http.get("/me"),
  updateProfile: (data) => http.patch("/me", data),
  changePassword: ({ currentPassword, newPassword }) => http.post("/me/password", { currentPassword, newPassword }),
  /** Thu hồi mọi refresh token (đăng xuất mọi thiết bị). */
  logoutEverywhere: () => http.post("/me/sessions/revocations"),
  listAddresses: () => http.get("/me/addresses"),
  createAddress: (data) => http.post("/me/addresses", data),
  updateAddress: (id, data) => http.put(`/me/addresses/${id}`, data),
  deleteAddress: (id) => http.delete(`/me/addresses/${id}`),
};
