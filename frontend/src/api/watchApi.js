import { http } from "./httpClient";

/** WatchController — chỉ tài khoản CUSTOMER. */
export const watchApi = {
  /** -> [{ productId, name, brand, imageUrl, currentPrice, watchedPrice, inStock, active, watchedAt }] */
  list: () => http.get("/watches"),
  /** -> { productId, watching, watchedAt } */
  status: (productId) => http.get(`/watches/${productId}`),
  watch: (productId) => http.put(`/watches/${productId}`),
  unwatch: (productId) => http.delete(`/watches/${productId}`),
  /** -> { marketingOptIn, optInAt } */
  marketing: () => http.get("/me/marketing"),
  setMarketing: (marketingOptIn) => http.put("/me/marketing", { marketingOptIn }),
};
