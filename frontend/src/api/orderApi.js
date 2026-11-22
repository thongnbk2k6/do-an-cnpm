import { http } from "./httpClient";

export const orderApi = {
  paymentOptions: () => http.get("/checkout/payment-options"),
  preview: () => http.post("/checkout/previews"),
  place: (body, checkoutKey) => http.post("/orders", body, {
    headers: checkoutKey ? { "Idempotency-Key": checkoutKey } : undefined,
  }),
  list: (params) => http.get("/orders", { params }),
  get: (id) => http.get(`/orders/${id}`),
  retryPayment: (id, previousPaymentId) => http.post(`/orders/${id}/payment-attempts`, { previousPaymentId }),
  requestCancel: (id, reason) => http.post(`/orders/${id}/cancellations`, { reason }),
};
