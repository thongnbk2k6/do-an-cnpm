import { useState } from "react";
import { useParams } from "react-router-dom";
import Icon from "../../../../components/ui/Icon/Icon";
import Button from "../../../../components/ui/Button/Button";
import Badge from "../../../../components/ui/Badge/Badge";
import Modal from "../../../../components/ui/Modal/Modal";
import { Alert, Card, ProductImage } from "../../../../components/ui/misc/misc";
import { PageLoader } from "../../../../components/ui/Spinner/Spinner";
import { AdminPageHeader } from "../../../../components/layout/AdminLayout/AdminLayout";
import { adminApi } from "../../../../api/adminApi";
import { useAllProducts } from "../../../catalog/hooks/useCatalog";
import { formatAddress } from "../../../account/components/AddressForm/AddressForm";
import { formatDateTime, formatVnd, orderCode } from "../../../../utils/format";
import OrderStatusBadge from "../../../orders/components/OrderStatusBadge";
import { paymentMethodLabel, paymentStatus } from "../../../orders/paymentStatus";
import { useAdminMutation, useAdminOrder } from "../../hooks/useAdmin";
import styles from "../../components/admin.module.css";

/** Chuyển trạng thái hợp lệ tiếp theo theo OrderStatus backend. */
const TRANSITIONS = {
  CONFIRMED: [{ to: "PROCESSING", label: "→ Đang chuẩn bị / giao", primary: true }, { to: "ON_HOLD", label: "Tạm giữ" }],
  ON_HOLD: [{ to: "PROCESSING", label: "→ Tiếp tục xử lý", primary: true }],
  PROCESSING: [{ to: "ON_HOLD", label: "Tạm giữ" }],
};

/** ADM-08 Chi tiết đơn (Ready to fulfill / Hold – out of stock / Shipped / Duyệt hủy). */
export default function AdminOrderDetailPage() {
  const { orderId } = useParams();
  const { data: order, isLoading } = useAdminOrder(orderId);
  const { data: products = [] } = useAllProducts();
  const [cancelOpen, setCancelOpen] = useState(false);
  const [tracking, setTracking] = useState("");
  const setStatus = useAdminMutation(({ status }) => adminApi.updateOrderStatus(orderId, status), "Đã cập nhật trạng thái đơn");
  const decide = useAdminMutation((approved) => adminApi.decideCancellation(orderId, approved), "Đã xử lý yêu cầu hủy");

  if (isLoading || !order) return <PageLoader />;
  const stockOf = (id) => products.find((p) => p.id === id)?.availableQuantity;
  const shortage = order.items.filter((i) => (stockOf(i.productId) ?? 0) < 0);
  const actions = TRANSITIONS[order.status] || [];
  const payment = paymentStatus(order);
  const usesSepay = order.paymentMethod === "SEPAY";

  return (
    <>
      <AdminPageHeader
        title={`Đơn ${orderCode(order)}`}
        description={`Đặt lúc ${formatDateTime(order.createdAt)} · ${paymentMethodLabel(order.paymentMethod)}`}
        actions={
          <>
            <Badge status={payment.tone}>Thanh toán: {payment.label}</Badge>
            <OrderStatusBadge status={order.status} />
          </>
        }
      />

      {order.status === "CANCEL_REQUESTED" && (
        <Alert
          tone="warning"
          title="Khách yêu cầu hủy đơn"
          action={!usesSepay && (
            <div style={{ display: "flex", gap: 8 }}>
              <Button size="sm" variant="secondary" onClick={() => decide.mutate(false)} loading={decide.isPending}>
                Từ chối
              </Button>
              <Button size="sm" variant="danger" onClick={() => decide.mutate(true)} loading={decide.isPending}>
                Duyệt hủy
              </Button>
            </div>
          )}
        >
          {order.cancelReason ? `Lý do: ${order.cancelReason}` : "Đơn đang xử lý nên cần nhân viên duyệt."}
        </Alert>
      )}
      {order.status === "ON_HOLD" && <Alert tone="error" title="Đơn đang tạm giữ">Kiểm tra tồn kho / thanh toán rồi tiếp tục xử lý hoặc liên hệ khách.</Alert>}
      {shortage.length > 0 && <Alert tone="error">Thiếu hàng: {shortage.map((i) => i.productName).join(", ")}</Alert>}

      <div className={styles.detail}>
        <div className={styles.stack}>
          <Card>
            <h2 className="h3" style={{ marginBottom: 12 }}>
              Sản phẩm & tồn kho
            </h2>
            <table className={styles.table}>
              <thead>
                <tr>
                  <th>Sản phẩm</th>
                  <th>SL</th>
                  <th>Tồn khả dụng</th>
                  <th className={styles.right}>Giá</th>
                </tr>
              </thead>
              <tbody>
                {order.items.map((i) => {
                  const stock = stockOf(i.productId);
                  return (
                    <tr key={i.productId}>
                      <td>
                        <span className={styles.productCell}>
                          <ProductImage src={products.find((p) => p.id === i.productId)?.imageUrl} productId={i.productId} alt={i.productName} size={32} iconSize={16} />
                          {i.productName}
                        </span>
                      </td>
                      <td>{i.quantity}</td>
                      <td>{stock == null ? "—" : stock > 0 ? stock : <Badge status="warning">Kho còn 0</Badge>}</td>
                      <td className={styles.right}>{formatVnd(i.unitPrice * i.quantity)}</td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
            <p style={{ textAlign: "right", marginTop: 12 }}>
              Tổng: <strong>{formatVnd(order.total)}</strong>
            </p>
          </Card>
          <Card>
            <h2 className="h3" style={{ marginBottom: 12 }}>
              Lịch sử đơn
            </h2>
            <ul className={styles.history}>
              <li>
                {formatDateTime(order.createdAt)} · Khách · Đặt hàng ({order.paymentMethod})
              </li>
              <li>Trạng thái hiện tại: {order.status}</li>
            </ul>
          </Card>
        </div>

        <div className={styles.stack}>
          <Card>
            <h2 className="h3" style={{ marginBottom: 8 }}>
              Khách hàng
            </h2>
            <p className="body-sm">
              {order.shippingAddress.recipientName} · {order.shippingAddress.phone}
            </p>
            <p className="body-sm text-secondary">{formatAddress(order.shippingAddress)}</p>
          </Card>
          <Card>
            <h2 className="h3" style={{ marginBottom: 8 }}>
              Xử lý giao hàng
            </h2>
            {actions.length ? (
              <div className={styles.stack}>
                <p className="body-sm text-secondary">Trạng thái hợp lệ tiếp theo:</p>
                {actions.map((a) => (
                  <Button key={a.to} variant={a.primary ? "primary" : "secondary"} block loading={setStatus.isPending && setStatus.variables?.status === a.to} onClick={() => setStatus.mutate({ status: a.to })}>
                    {a.label}
                  </Button>
                ))}
                <label className="body-sm" htmlFor="tracking">
                  Mã vận đơn
                </label>
                <input id="tracking" className={styles.select} value={tracking} onChange={(e) => setTracking(e.target.value)} placeholder="Nhập sau khi bàn giao GHN" />
                {!usesSepay && <Button variant="secondary" block onClick={() => setCancelOpen(true)}>Hủy đơn</Button>}
              </div>
            ) : (
              <p className="body-sm text-secondary">
                <Icon name="info" size={14} style={{ display: "inline", verticalAlign: "-2px" }} /> Không có thao tác cho trạng thái này.
              </p>
            )}
          </Card>
          <p className="caption text-tertiary">Mọi chuyển trạng thái ghi Audit log; đơn của khách (ORD-02) cập nhật ngay.</p>
        </div>
      </div>

      <Modal
        open={cancelOpen}
        onClose={() => setCancelOpen(false)}
        title={`Hủy đơn ${orderCode(order)}?`}
        icon="alert"
        tone="error"
        footer={
          <>
            <Button variant="secondary" onClick={() => setCancelOpen(false)}>
              Không
            </Button>
            <Button variant="danger" loading={setStatus.isPending} onClick={() => setStatus.mutate({ status: "CANCELLED" }, { onSuccess: () => setCancelOpen(false) })}>
              Hủy đơn
            </Button>
          </>
        }
      >
        Đơn sẽ chuyển sang “Đã hủy” và khách hàng sẽ thấy trạng thái này ngay.
      </Modal>
    </>
  );
}
