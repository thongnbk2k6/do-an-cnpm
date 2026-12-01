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
  updateStaffRole: (id, role) => http.patch(`/admin/staff/${id}/role`, { role }),

  /** TODO(backend): chưa có audit log endpoint */
  listAudit: (params) => http.get("/admin/audit", { params }),
};
