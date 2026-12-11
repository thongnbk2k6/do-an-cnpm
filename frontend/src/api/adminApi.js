import { http } from "./httpClient";
import { fetchAllPages } from "./pagination";
import { withProductImages } from "../utils/productImages";

/** AdminController + admin routes của Product/Category/Order controller. Yêu cầu role STAFF/OWNER. */
export const adminApi = {
  // Sản phẩm
  listProducts: (params) => http.get("/admin/products", { params }).then(withProductImages),
  listAllProducts: (params) => fetchAllPages((pageParams) => http.get("/admin/products", { params: pageParams }), params).then(withProductImages),
  createProduct: (data) => http.post("/admin/products", data),
  updateProduct: (id, data) => http.patch(`/admin/products/${id}`, data),
  deleteProduct: (id) => http.delete(`/admin/products/${id}`),
  setProductStatus: (id, active) => http.patch(`/admin/products/${id}/status`, { active }),
  createCategory: (data) => http.post("/admin/categories", data),
  updateCategory: (id, data) => http.patch(`/admin/categories/${id}`, data),
  deleteCategory: (id) => http.delete(`/admin/categories/${id}`),

  // Tồn kho
  adjustInventory: (productId, { change, reason }) => http.post(`/admin/inventory/${productId}/adjustments`, { change, reason }),
  inventoryReport: (params) => http.get("/admin/reports/inventory", { params }),

  // Đơn hàng
  listOrders: (params) => http.get("/admin/orders", { params }),
  listAllOrders: (params) => fetchAllPages((pageParams) => http.get("/admin/orders", { params: pageParams }), params),
  getOrder: (id) => http.get(`/admin/orders/${id}`),
  updateOrderStatus: (id, status) => http.patch(`/admin/orders/${id}/status`, { status }),
  decideCancellation: (id, approved) => http.post(`/admin/orders/${id}/cancellation-decisions`, { approved }),
  /** Đơn SePay chờ hoàn tiền: nhân viên nhập mã giao dịch chuyển khoản → REFUNDED. */
  confirmRefund: (id, evidenceRef) => http.post(`/admin/orders/${id}/refund-confirmations`, { evidenceRef }),
  /** Quy tắc tương thích (FR-30): không xoá, chỉ bật/tắt. */
  listCompatibilityRules: () => http.get("/admin/compatibility-rules"),
  ruleSpecOptions: () => http.get("/admin/compatibility-rules/spec-options"),
  createCompatibilityRule: (body) => http.post("/admin/compatibility-rules", body),
  updateCompatibilityRule: (id, body) => http.put(`/admin/compatibility-rules/${id}`, body),
  setCompatibilityRuleStatus: (id, active) => http.patch(`/admin/compatibility-rules/${id}/status`, { active }),
  /** body { ruleId } hoặc { rule }, cases: [{ productIds, expected }] */
  testCompatibilityRule: (body) => http.post("/admin/compatibility-rules/tests", body),
  /** Thanh toán SePay cần xem lại (trả trễ, sai lệch); status OPEN | RESOLVED | ALL. */
  listPaymentReviews: (params) => http.get("/admin/payment-reviews", { params }),
  /** body { action: "REFUNDED" | "NO_ACTION", reference } */
  resolvePaymentReview: (id, body) => http.post(`/admin/payment-reviews/${id}/resolutions`, body),

  // Vận chuyển
  /** API-70: { carrier, trackingNumber } — PROCESSING → READY_TO_SHIP. */
  createShipment: (id, body) => http.post(`/admin/orders/${id}/shipments`, body),
  /** API-84: sửa hãng / mã vận đơn khi còn READY_TO_SHIP. */
  updateShipment: (id, body) => http.patch(`/admin/orders/${id}/shipments`, body),
  /** API-71: event = PICKED_UP | DELIVERED | FAILED | RETRY | RETURNED. */
  syncDelivery: (id, event) => http.post(`/admin/orders/${id}/delivery-syncs`, { event }),
  /** API-85: [{ orderId, recipientName, total, confirmedAt }]. */
  receiptConfirmations: (params) => http.get("/admin/notifications/receipt-confirmations", { params }),

  // Báo cáo
  salesReport: ({ from, to }) => http.get("/admin/reports/sales", { params: { from, to } }),

  // Nhân viên
  listStaff: (params) => http.get("/admin/staff", { params }),
  createStaff: (data) => http.post("/admin/staff", data),
  /** Owner cấp/thu quyền: permissions ⊆ ["FLASH_SALE_MANAGE", "CRM_MARKETING"]; quyền mặc định giữ nguyên. */
  updateStaffPermissions: (id, permissions) => http.patch(`/admin/staff/${id}/permissions`, { permissions }),
  updateStaffRole: (id, role) => http.patch(`/admin/staff/${id}/role`, { role }),

  /** Audit log (OWNER): { items: [{ id, at, actor, actorEmail, action, resourceType, resourceId, target, detail }] }. */
  listAudit: (params) => http.get("/admin/audit", { params }),
};
