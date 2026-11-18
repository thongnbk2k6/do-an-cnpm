import { useLocation, useParams } from "react-router-dom";
import { useQuery } from "@tanstack/react-query";
import Icon from "../../../../components/ui/Icon/Icon";
import Button from "../../../../components/ui/Button/Button";
import { PageLoader } from "../../../../components/ui/Spinner/Spinner";
import { orderApi } from "../../../../api/orderApi";
import { useAuth } from "../../../auth/AuthContext";
import { formatAddress } from "../../../account/components/AddressForm/AddressForm";
import { formatVnd, orderCode } from "../../../../utils/format";
import styles from "../../components/Checkout.module.css";

const PAYMENT_LABEL = { COD: "Thanh toán khi nhận hàng", VNPAY: "VNPay", MOMO: "Ví MoMo" };

/** CHK-02 Kết quả đặt hàng: Success / Pending (chờ cổng thanh toán xác nhận). */
export default function CheckoutResultPage() {
  const { orderId } = useParams();
  const { state } = useLocation();
  const { user } = useAuth();
  const { data: order, isLoading } = useQuery({ queryKey: ["order", orderId], queryFn: () => orderApi.get(orderId), initialData: state?.order });

  if (isLoading || !order) return <PageLoader />;
  const pending = order.status === "ON_HOLD";
  const eta = new Date(new Date(order.createdAt).getTime() + 2 * 864e5).toLocaleDateString("vi-VN", { day: "2-digit", month: "2-digit" });
  const eta2 = new Date(new Date(order.createdAt).getTime() + 4 * 864e5).toLocaleDateString("vi-VN", { day: "2-digit", month: "2-digit" });

  return (
    <div className={styles.result}>
      <span className={`${styles.resultIcon} ${pending ? styles.resultPending : styles.resultSuccess}`}>
        <Icon name={pending ? "refresh" : "check"} size={32} />
      </span>
      <h1 className="h1">{pending ? "Đang chờ xác nhận thanh toán" : "Đặt hàng thành công!"}</h1>
      <p>
        Mã đơn hàng: <strong>{orderCode(order)}</strong>
      </p>
      <p className="body-sm text-secondary">
        <Icon name="mail" size={14} style={{ display: "inline", verticalAlign: "-2px" }} /> Email xác nhận đã gửi tới {user?.email} · Dự kiến giao: {eta}–{eta2}
      </p>
      <div className={styles.resultCards}>
        <div>
          <strong>Giao tới</strong>
          {order.shippingAddress.recipientName} · {order.shippingAddress.phone}
          <br />
          {formatAddress(order.shippingAddress)}
        </div>
        <div>
          <strong>Thanh toán</strong>
          {PAYMENT_LABEL[order.paymentMethod] || order.paymentMethod} · {pending ? "Chờ xác nhận" : order.paymentMethod === "COD" ? "Trả khi nhận hàng" : "Đã thanh toán"}
          <br />
          {formatVnd(order.total)}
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
          Tiếp tục mua sắm
        </Button>
      </div>
    </div>
  );
}
