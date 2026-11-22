const METHOD_LABEL = {
  COD: "Thanh toán khi nhận hàng",
  SEPAY: "SePay",
  VNPAY: "VNPay",
  MOMO: "Ví MoMo",
};

const PENDING = { label: "Chờ xác nhận thanh toán", tone: "warning" };
const PAYMENT_STATUS = {
  PENDING,
  FAILED: { label: "Thanh toán thất bại", tone: "error" },
  CANCELLED: { label: "Phiên thanh toán đã hủy", tone: "neutral" },
  EXPIRED: { label: "Phiên thanh toán đã hết hạn", tone: "neutral" },
};

export function paymentMethodLabel(method) {
  return METHOD_LABEL[method] || method;
}

export function paymentStatus(order) {
  if (order.status === "REFUNDED") return { label: "Đã hoàn tiền", tone: "info" };
  if (order.status === "REFUND_PENDING") return { label: "Chờ hoàn tiền", tone: "warning" };
  if (order.paymentMethod === "COD") return { label: "Trả khi nhận hàng", tone: "neutral" };
  if (order.payment?.status === "SUCCESS") {
    return order.payment.appliedToOrder
      ? { label: "Đã thanh toán", tone: "success" }
      : { label: "Đã nhận tiền, chờ xử lý", tone: "warning" };
  }
  return PAYMENT_STATUS[order.payment?.status]
    || (order.status === "PENDING_PAYMENT" ? PENDING : { label: "Chưa ghi nhận thanh toán", tone: "neutral" });
}
