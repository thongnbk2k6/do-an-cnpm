import { http } from "./httpClient";

/** CartController — /api/v1/cart. Mọi hàm trả về CartResponse {items:[{productId,name,price,quantity,subtotal,available,availableQuantity}], total} */
export const cartApi = {
  get: () => http.get("/cart"),
  addItem: (productId, quantity = 1) => http.post("/cart/items", { productId, quantity }),
  updateItem: (productId, quantity) => http.patch(`/cart/items/${productId}`, { quantity }),
  removeItem: (productId) => http.delete(`/cart/items/${productId}`),
};
