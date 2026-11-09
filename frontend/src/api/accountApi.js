import { http } from "./httpClient";

/**
 * Tài khoản khách hàng (ACC-01~03).
 * TODO(backend): các endpoint /me* chưa có ở Spring — hiện chỉ chạy với mock.
 */
export const accountApi = {
  getProfile: () => http.get("/me"),
  updateProfile: (data) => http.patch("/me", data),
  changePassword: ({ currentPassword, newPassword }) => http.post("/me/password", { currentPassword, newPassword }),
  listAddresses: () => http.get("/me/addresses"),
  createAddress: (data) => http.post("/me/addresses", data),
  updateAddress: (id, data) => http.put(`/me/addresses/${id}`, data),
  deleteAddress: (id) => http.delete(`/me/addresses/${id}`),
};
