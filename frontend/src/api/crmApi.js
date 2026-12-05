import { API_BASE, http } from "./httpClient";
import { tokenStore } from "./tokenStore";

/** CrmInsightController — /api/v1/admin/crm. Cần role STAFF/OWNER + quyền CRM_MARKETING. */
export const crmApi = {
  /** -> { crm: boolean, staffId } (không ném 403, dùng để ẩn/hiện menu) */
  access: () => http.get("/admin/crm/access"),
  /** -> { stageCounts: {LEAD, ENGAGED, CUSTOMER, REPEAT, AT_RISK}, totalCustomers, unassignedHotLeads } */
  overview: () => http.get("/admin/crm/overview"),
  /** -> [{ rank, productId, name, brand, imageUrl, price, stock, visitors, views, engaged, addToCart, addToBuild, watches, score }] */
  topProducts: ({ days = 30, limit = 10 } = {}) => http.get("/admin/crm/top-products", { params: { days, limit } }),
  /** params: { stage, assignee ("me" | staffId), q, page (0-based), size } -> { content, page, size, totalElements, totalPages } */
  customers: (params) => http.get("/admin/crm/customers", { params }),
  /** -> hồ sơ 360°: thông tin, giai đoạn, interests (top sở thích), recentActivity */
  customer: (id) => http.get(`/admin/crm/customers/${id}`),
  /** staffId = null để bỏ giao */
  assign: (id, staffId) => http.patch(`/admin/crm/customers/${id}/assignee`, { staffId }),
  staff: () => http.get("/admin/crm/staff"),
  refreshProfiles: () => http.post("/admin/crm/profiles/refresh"),
};

/** CrmNoticeController — đề xuất thông báo sản phẩm (hệ thống đề xuất, staff bấm gửi). */
export const noticeApi = {
  /** status: PENDING_APPROVAL | SENT | DISMISSED | undefined (tất cả) */
  list: (status) => http.get("/admin/crm/notices", { params: { status } }),
  /** -> HTML email (chuỗi) */
  preview: (id, message) => previewHtml(id, message),
  send: (id, message) => http.post(`/admin/crm/notices/${id}/send`, { message }),
  dismiss: (id, message) => http.post(`/admin/crm/notices/${id}/dismiss`, { message }),
};

/** preview trả text/html chứ không phải JSON nên gọi fetch trực tiếp (kèm token). */
async function previewHtml(id, message) {
  const res = await fetch(`${API_BASE}/admin/crm/notices/${id}/preview`, {
    method: "POST",
    headers: { "Content-Type": "application/json", Authorization: `Bearer ${tokenStore.get()?.accessToken}` },
    body: JSON.stringify({ message }),
  });
  if (!res.ok) throw new Error(`Không xem trước được email (${res.status})`);
  return res.text();
}
