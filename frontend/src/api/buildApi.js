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
 * AI Builder (BLD-02) — AiBuilderController /api/v1/ai. Dùng được khi chưa đăng nhập.
 * constraints = {budget, purpose, cpuBrand, gpuBrand, resolution, priorities[], owned[]} (xem ai/aiMapping.js)
 * extract  {prompt, previous} -> {status: NEEDS_CONFIRMATION|NEEDS_INFO|FALLBACK, constraints, missing[], question, prompt}
 * generate {constraints}      -> {items:[{productId, category, name, price, quantity, reason}], total, budget,
 *                                 valid, issues:[{rule, status, message}], tradeOffs[], unmet[], summary}
 */
export const aiBuildApi = {
  extract: (prompt, previous = null) => http.post("/ai/constraints", { prompt, previous }),
  generate: (constraints) => http.post("/ai/builds", { constraints }),
};
