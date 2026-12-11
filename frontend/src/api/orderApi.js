import { http } from "./httpClient";

export const orderApi = {
  paymentOptions: () => http.get("/checkout/payment-options"),
  /** productIds: sản phẩm được chọn để thanh toán (bỏ trống = cả giỏ). */
  preview: (productIds) => http.post("/checkout/previews", productIds ? { productIds } : undefined),
  place: (body, checkoutKey) => http.post("/orders", body, {
    headers: checkoutKey ? { "Idempotency-Key": checkoutKey } : undefined,
  }),
  list: (params) => http.get("/orders", { params }),
  get: (id) => http.get(`/orders/${id}`),
  retryPayment: (id, previousPaymentId) => http.post(`/orders/${id}/payment-attempts`, { previousPaymentId }),
  requestCancel: (id, reason) => http.post(`/orders/${id}/cancellations`, { reason }),
  /** API-83: khách xác nhận đã nhận hàng, DELIVERED → COMPLETED. */
  confirmReceipt: (id) => http.post(`/orders/${id}/receipt-confirmations`),
};
