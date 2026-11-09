import { http } from "./httpClient";

/**
 * PCBuildController — /api/v1/builds.
 * BuildResponse {buildId, name, targetBudget, total, items:[{productId, category, name, price, quantity, active, availableQuantity}],
 *                compatibility:[{rule, status: PASS|WARNING|UNKNOWN, message}]}
 */
export const buildApi = {
  create: ({ name, targetBudget } = {}) => http.post("/builds", { name, targetBudget }),
  list: () => http.get("/builds"),
  get: (buildId) => http.get(`/builds/${buildId}`),
  /** Đổi tên và/hoặc ngân sách cấu hình. */
  update: (buildId, data) => http.patch(`/builds/${buildId}`, data),
  selectItem: (buildId, productId, quantity = 1) => http.put(`/builds/${buildId}/items`, { productId, quantity }),
  removeItem: (buildId, productId) => http.delete(`/builds/${buildId}/items/${productId}`),
  remove: (buildId) => http.delete(`/builds/${buildId}`),
  /** Thêm toàn bộ build vào giỏ -> CartResponse */
  addToCart: (buildId) => http.post(`/builds/${buildId}/cart`),
};

/**
 * Build bằng AI (BLD-02).
 * TODO(backend): chưa có endpoint — body {budget, purpose: GAMING|OFFICE|WORKSTATION, preferences, prompt}
 * -> {summary, items:[{productId, category, name, price, quantity, reason}], total, compatibility}
 */
export const aiBuildApi = {
  generate: (payload) => http.post("/ai/builds", payload),
};
