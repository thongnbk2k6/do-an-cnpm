import { http } from "./httpClient";

/**
 * OrderController.
 * OrderResponse {orderId, status: CONFIRMED|PROCESSING|ON_HOLD|CANCEL_REQUESTED|CANCELLED, total, paymentMethod,
 *                shippingAddress:{recipientName, phone, street, ward, province}, createdAt, items:[{productId, productName, unitPrice, quantity}]}
 */
export const orderApi = {
  /** Kiểm tra lại giá + tồn kho trước khi đặt -> CartResponse */
  preview: () => http.post("/checkout/previews"),
  /** body {shippingAddress, paymentMethod:"COD", confirmedTotal} */
  place: (body) => http.post("/orders", body),
  list: (params) => http.get("/orders", { params }),
  get: (id) => http.get(`/orders/${id}`),
  requestCancel: (id, reason) => http.post(`/orders/${id}/cancellations`, { reason }),
};
