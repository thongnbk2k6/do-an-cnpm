import { useState } from "react";
import { useLocation, useParams } from "react-router-dom";
import { useQuery } from "@tanstack/react-query";
import Icon from "../../../../components/ui/Icon/Icon";
import Button from "../../../../components/ui/Button/Button";
import { PageLoader } from "../../../../components/ui/Spinner/Spinner";
import { Alert } from "../../../../components/ui/misc/misc";
import { orderApi } from "../../../../api/orderApi";
import { formatAddress } from "../../../account/components/AddressForm/AddressForm";
import { useSepayOrderExpired } from "../../../orders/hooks/useOrders";
import { paymentMethodLabel, paymentStatus } from "../../../orders/paymentStatus";
import { formatDateTime, formatVnd, orderCode } from "../../../../utils/format";
import styles from "../../components/Checkout.module.css";

const CLOSED_HEADINGS = {
  CANCELLED: "Đơn hàng đã hủy",
  REFUND_PENDING: "Đơn hàng đang chờ hoàn tiền",
  REFUNDED: "Đơn hàng đã được hoàn tiền",
};

export default function CheckoutResultPage() {
  const { orderId } = useParams();
  return <CheckoutResult key={orderId} orderId={orderId} />;
}

function CheckoutResult({ orderId }) {
  const { state, search } = useLocation();
  const [pollUntil] = useState(() => Date.now() + 60_000);
  const { data: order, error, isLoading, isFetching, refetch } = useQuery({
    queryKey: ["order", orderId],
    queryFn: () => orderApi.get(orderId),
    initialData: state?.order?.orderId === orderId ? state.order : undefined,
    refetchOnMount: "always",
    refetchInterval: (query) =>
      query.state.data?.status === "PENDING_PAYMENT" && Date.now() < pollUntil ? 3000 : false,
  });
  const expired = useSepayOrderExpired(order);

  if (isLoading) return <PageLoader />;
  if (!order || error?.status === 404 || error?.status === 403) {
    return (
      <div className={styles.result}>
        <Alert tone="error" title={error?.status === 404 ? "Không tìm thấy đơn hàng" : "Không thể tải đơn hàng"} />
        <div className={styles.resultActions}>
          <Button variant="secondary" onClick={() => refetch()} loading={isFetching}>Tải lại đơn hàng</Button>
          <Button to="/account/orders">Xem đơn hàng của tôi</Button>
        </div>
      </div>
    );
  }

  const returnReason = new URLSearchParams(search).get("sepay");
  const pending = order.status === "PENDING_PAYMENT" && !expired;
  const pendingSepay = pending && order.paymentMethod === "SEPAY";
  const closedHeading = expired ? "Đã hết hạn thanh toán" : CLOSED_HEADINGS[order.status];
  const pendingHeading = returnReason === "success" ? "Đang chờ xác nhận thanh toán" : "Chờ thanh toán";
  const heading = closedHeading || (pending ? pendingHeading : "Đặt hàng thành công!");
  const payment = paymentStatus(order);
  const iconTone = pending ? styles.resultPending : closedHeading ? styles.resultClosed : styles.resultSuccess;
  const eta = new Date(new Date(order.createdAt).getTime() + 2 * 864e5).toLocaleDateString("vi-VN", { day: "2-digit", month: "2-digit" });
  const eta2 = new Date(new Date(order.createdAt).getTime() + 4 * 864e5).toLocaleDateString("vi-VN", { day: "2-digit", month: "2-digit" });

  return (
    <div className={styles.result}>
      <span className={`${styles.resultIcon} ${iconTone}`}>
        <Icon name={pending || closedHeading ? "info" : "check"} size={32} />
      </span>
      <h1 className="h1" aria-live="polite">{heading}</h1>
      <p>
        Mã đơn hàng: <strong>{orderCode(order)}</strong>
      </p>
      {!pending && !closedHeading && (order.paymentMethod === "COD" || payment.tone === "success") && (
        <p className="body-sm text-secondary">Dự kiến giao: {eta}–{eta2}</p>
      )}
      {pendingSepay && ["cancel", "error"].includes(returnReason) && (
        <Alert tone="warning" title={returnReason === "cancel" ? "Bạn đã rời trang thanh toán" : "Phiên thanh toán SePay gặp lỗi"}>
          Nếu vừa chuyển khoản, hãy làm mới trạng thái. Để thanh toán lại hoặc hủy đơn, chọn Xem đơn hàng.
        </Alert>
      )}
      {pendingSepay && state?.handoffFailed && <Alert tone="warning">Không thể mở trang SePay. Bạn có thể thử lại trong chi tiết đơn hàng.</Alert>}
      {pendingSepay && order.reservedUntil && <p className="body-sm text-secondary">Giữ hàng đến {formatDateTime(order.reservedUntil)}</p>}
      {error && <Alert tone="warning">Chưa thể cập nhật trạng thái mới nhất của đơn hàng.</Alert>}
      <div className={styles.resultCards}>
        <div>
          <strong>Giao tới</strong>
          {order.shippingAddress.recipientName} · {order.shippingAddress.phone}
          <br />
          {formatAddress(order.shippingAddress)}
        </div>
        <div className={styles.resultPayment}>
          <div>
            <strong>Thanh toán</strong>
            {paymentMethodLabel(order.paymentMethod)} · {expired ? "Đã hết hạn thanh toán" : payment.label}
            <br />
            {formatVnd(order.total)}
          </div>
          {(pending || error) && (
            <Button
              iconOnly
              variant="secondary"
              icon="refresh"
              aria-label="Làm mới trạng thái thanh toán"
              title="Làm mới trạng thái thanh toán"
              loading={isFetching}
              onClick={() => refetch()}
            />
          )}
        </div>
      </div>
      <ul className={styles.resultLines}>
        {order.items.map((i) => (
          <li key={i.productId}>
            <span>
              {i.productName} ×{i.quantity}
            </span>
            <span>{formatVnd(i.unitPrice * i.quantity)}</span>
          </li>
        ))}
      </ul>
      <div className={styles.resultActions}>
        <Button to={`/account/orders/${order.orderId}`}>Xem đơn hàng</Button>
        <Button variant="secondary" to="/products">
          {expired ? "Đặt đơn mới" : "Tiếp tục mua sắm"}
        </Button>
      </div>
    </div>
  );
}
