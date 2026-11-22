import { http } from "./httpClient";

/**
 * ComboController — PC lắp sẵn.
 * ComboResponse {comboId, name, description, useCase, total, available,
 *                items: [{productId, category, name, price, quantity, active, availableQuantity}]}
 */
export const comboApi = {
  list: (useCase) => http.get("/combos", { params: useCase ? { useCase } : undefined, auth: false }),
  get: (comboId) => http.get(`/combos/${comboId}`, { auth: false }),
  /** Thêm toàn bộ linh kiện của combo vào giỏ (chỉ tài khoản khách hàng) -> CartResponse */
  addToCart: (comboId) => http.post(`/combos/${comboId}/cart`),
};
