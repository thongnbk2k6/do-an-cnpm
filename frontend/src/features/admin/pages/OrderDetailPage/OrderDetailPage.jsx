import { useState } from "react";
import { useParams } from "react-router-dom";
import Icon from "../../../../components/ui/Icon/Icon";
import Button from "../../../../components/ui/Button/Button";
import Badge from "../../../../components/ui/Badge/Badge";
import Modal from "../../../../components/ui/Modal/Modal";
import Input from "../../../../components/ui/Input/Input";
import { Alert, Card, ProductImage } from "../../../../components/ui/misc/misc";
import { PageLoader } from "../../../../components/ui/Spinner/Spinner";
import { useToast } from "../../../../components/ui/Toast/ToastContext";
import { AdminPageHeader } from "../../../../components/layout/AdminLayout/AdminLayout";
import { adminApi } from "../../../../api/adminApi";
import { useAllProducts } from "../../../catalog/hooks/useCatalog";
import { formatAddress } from "../../../account/components/AddressForm/AddressForm";
import { formatDateTime, formatVnd, orderCode } from "../../../../utils/format";
import { AUTO_COMPLETE_DAYS, CARRIERS, SHIPMENT_STATUS } from "../../../../utils/constants";
import OrderStatusBadge from "../../../orders/components/OrderStatusBadge";
import { paymentMethodLabel, paymentStatus } from "../../../orders/paymentStatus";
import { useAdminMutation, useAdminOrder } from "../../hooks/useAdmin";
import styles from "../../components/admin.module.css";

/** Chuyển trạng thái trước khi giao (API-69). Các bước giao hàng đi qua API-70/71. */
const TRANSITIONS = {
  CONFIRMED: [{ to: "PROCESSING", label: "→ Bắt đầu chuẩn bị hàng", primary: true }, { to: "ON_HOLD", label: "Tạm giữ" }],
  ON_HOLD: [{ to: "PROCESSING", label: "→ Tiếp tục xử lý", primary: true }],
  PROCESSING: [{ to: "ON_HOLD", label: "Tạm giữ" }],
};

/** Sự kiện giao hàng hợp lệ (API-71) theo trạng thái đơn. */
const DELIVERY_EVENTS = {
  READY_TO_SHIP: [{ event: "PICKED_UP", label: "Shipper đã lấy hàng", primary: true }],
  SHIPPING: [
    { event: "DELIVERED", label: "Giao thành công", primary: true },
    { event: "FAILED", label: "Giao thất bại", variant: "danger" },
  ],
  DELIVERY_FAILED: [
    { event: "RETRY", label: "Giao lại", primary: true },
    { event: "RETURNED", label: "Nhận hàng hoàn về kho", variant: "secondary", confirm: true },
  ],
};

const EVENT_MESSAGES = {
  PICKED_UP: "Đơn đã chuyển sang Đang giao",
  DELIVERED: "Đã ghi nhận giao thành công",
  FAILED: "Đã ghi nhận giao thất bại",
  RETRY: "Đơn đã được giao lại",
  RETURNED: "Đã nhận hàng hoàn và cộng lại tồn kho",
};

/** ADM-08 Chi tiết đơn (Ready to fulfill / Hold – out of stock / Shipped / Duyệt hủy). */
export default function AdminOrderDetailPage() {
  const { orderId } = useParams();
  const { data: order, isLoading } = useAdminOrder(orderId);
  const { data: products = [] } = useAllProducts();
  const [returnOpen, setReturnOpen] = useState(false);
  const [editingShipment, setEditingShipment] = useState(false);
  const [refundRef, setRefundRef] = useState("");
  const setStatus = useAdminMutation(({ status }) => adminApi.updateOrderStatus(orderId, status), "Đã cập nhật trạng thái đơn");
  const decide = useAdminMutation((approved) => adminApi.decideCancellation(orderId, approved), "Đã xử lý yêu cầu hủy");
  const refund = useAdminMutation((ref) => adminApi.confirmRefund(orderId, ref), "Đã xác nhận hoàn tiền");
  const createShipment = useAdminMutation((body) => adminApi.createShipment(orderId, body), "Đã tạo vận đơn");
  const updateShipment = useAdminMutation((body) => adminApi.updateShipment(orderId, body), "Đã cập nhật vận đơn");
  const sync = useAdminMutation((event) => adminApi.syncDelivery(orderId, event));
  const toast = useToast();

  if (isLoading || !order) return <PageLoader />;
  const stockOf = (id) => products.find((p) => p.id === id)?.availableQuantity;
  const shortage = order.items.filter((i) => (stockOf(i.productId) ?? 0) < 0);
  const actions = TRANSITIONS[order.status] || [];
  const events = DELIVERY_EVENTS[order.status] || [];
  const payment = paymentStatus(order);
  const usesSepay = order.paymentMethod === "SEPAY";
  const runEvent = (event, options) =>
    sync.mutate(event, { onSuccess: () => toast.success(EVENT_MESSAGES[event]), ...options });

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
          action={(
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
          {order.cancelReason ? `Lý do: ${order.cancelReason}. ` : "Đơn đang xử lý nên cần nhân viên duyệt. "}
          {usesSepay && "Đơn đã thanh toán SePay: duyệt hủy sẽ trả hàng về kho và chuyển sang Chờ hoàn tiền."}
        </Alert>
      )}
      {order.status === "ON_HOLD" && <Alert tone="error" title="Đơn đang tạm giữ">Kiểm tra tồn kho / thanh toán rồi tiếp tục xử lý hoặc liên hệ khách.</Alert>}
      {order.status === "DELIVERY_FAILED" && (
        <Alert tone="error" title={`Giao thất bại (${order.shipment?.failedAttempts ?? 1} lần)`}>
          Liên hệ khách để hẹn giao lại, hoặc nhận hàng hoàn khi hàng đã về kho.
        </Alert>
      )}
      {order.status === "REFUND_PENDING" && (
        <Alert
          tone="warning"
          title="Chờ hoàn tiền"
          action={
            <div style={{ display: "flex", gap: 8, alignItems: "center" }}>
              <Input
                aria-label="Mã giao dịch hoàn tiền"
                placeholder="Mã giao dịch chuyển khoản"
                value={refundRef}
                maxLength={128}
                onChange={(e) => setRefundRef(e.target.value)}
              />
              <Button
                size="sm"
                disabled={!refundRef.trim()}
                loading={refund.isPending}
                onClick={() => refund.mutate(refundRef.trim(), { onSuccess: () => setRefundRef("") })}
              >
                Xác nhận đã hoàn tiền
              </Button>
            </div>
          }
        >
          Hàng đã về kho. Chuyển khoản trả {formatVnd(order.total)} cho khách rồi nhập mã giao dịch ngân hàng để hoàn tất.
        </Alert>
      )}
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
          {order.shipment && (
            <Card>
              <h2 className="h3" style={{ marginBottom: 8 }}>
                Vận đơn
              </h2>
              {editingShipment ? (
                <ShipmentForm
                  initial={order.shipment}
                  submitLabel="Lưu vận đơn"
                  loading={updateShipment.isPending}
                  onCancel={() => setEditingShipment(false)}
                  onSubmit={(body) => updateShipment.mutate(body, { onSuccess: () => setEditingShipment(false) })}
                />
              ) : (
                <>
                  <dl className={styles.shipment}>
                    <dt>Đơn vị</dt>
                    <dd>{order.shipment.carrier}</dd>
                    <dt>Mã vận đơn</dt>
                    <dd><strong>{order.shipment.trackingNumber}</strong></dd>
                    <dt>Trạng thái</dt>
                    <dd>{SHIPMENT_STATUS[order.shipment.status] || order.shipment.status}</dd>
                    {order.shipment.failedAttempts > 0 && (<><dt>Giao thất bại</dt><dd>{order.shipment.failedAttempts} lần</dd></>)}
                    {order.shipment.shippedAt && (<><dt>Lấy hàng</dt><dd>{formatDateTime(order.shipment.shippedAt)}</dd></>)}
                    {order.shipment.deliveredAt && (<><dt>Đã giao</dt><dd>{formatDateTime(order.shipment.deliveredAt)}</dd></>)}
                    {order.shipment.returnedAt && (<><dt>Hoàn về kho</dt><dd>{formatDateTime(order.shipment.returnedAt)}</dd></>)}
                    {order.completedAt && (<><dt>Hoàn thành</dt><dd>{formatDateTime(order.completedAt)}</dd></>)}
                  </dl>
                  {order.status === "READY_TO_SHIP" && (
                    <Button size="sm" variant="ghost" icon="pen" onClick={() => setEditingShipment(true)}>
                      Sửa vận đơn
                    </Button>
                  )}
                </>
              )}
            </Card>
          )}
          {order.refund && (
            <Card>
              <h2 className="h3" style={{ marginBottom: 8 }}>
                Hoàn tiền
              </h2>
              <dl className={styles.shipment}>
                <dt>Số tiền</dt>
                <dd><strong>{formatVnd(order.refund.amount)}</strong></dd>
                <dt>Trạng thái</dt>
                <dd>{order.refund.status === "SUCCESS" ? "Đã chuyển khoản" : "Chờ chuyển khoản"}</dd>
                {order.refund.evidenceRef && (<><dt>Mã giao dịch</dt><dd className={styles.mono}>{order.refund.evidenceRef}</dd></>)}
                {order.refund.completedAt && (<><dt>Ngày hoàn</dt><dd>{formatDateTime(order.refund.completedAt)}</dd></>)}
              </dl>
            </Card>
          )}
          <Card>
            <h2 className="h3" style={{ marginBottom: 8 }}>
              Xử lý giao hàng
            </h2>
            {actions.length || events.length || order.status === "PROCESSING" ? (
              <div className={styles.stack}>
                {order.status === "PROCESSING" && (
                  <>
                    <p className="body-sm text-secondary">Đóng gói xong thì tạo vận đơn để bàn giao đơn vị vận chuyển.</p>
                    <ShipmentForm submitLabel="Tạo vận đơn" loading={createShipment.isPending} onSubmit={(body) => createShipment.mutate(body)} />
                  </>
                )}
                {events.map((e) => (
                  <Button
                    key={e.event}
                    variant={e.primary ? "primary" : e.variant || "secondary"}
                    block
                    loading={sync.isPending && sync.variables === e.event}
                    disabled={sync.isPending}
                    onClick={() => (e.confirm ? setReturnOpen(true) : runEvent(e.event))}
                  >
                    {e.label}
                  </Button>
                ))}
                {actions.length > 0 && <p className="body-sm text-secondary">Trạng thái hợp lệ tiếp theo:</p>}
                {actions.map((a) => (
                  <Button key={a.to} variant={a.primary ? "primary" : "secondary"} block loading={setStatus.isPending && setStatus.variables?.status === a.to} onClick={() => setStatus.mutate({ status: a.to })}>
                    {a.label}
                  </Button>
                ))}
              </div>
            ) : order.status === "DELIVERED" ? (
              <p className="body-sm text-secondary">
                <Icon name="info" size={14} style={{ display: "inline", verticalAlign: "-2px" }} /> Chờ khách xác nhận đã nhận hàng; đơn tự hoàn thành sau {AUTO_COMPLETE_DAYS} ngày.
              </p>
            ) : (
              <p className="body-sm text-secondary">
                <Icon name="info" size={14} style={{ display: "inline", verticalAlign: "-2px" }} /> Không có thao tác cho trạng thái này.
              </p>
            )}
          </Card>
          <p className="caption text-tertiary">Mọi chuyển trạng thái ghi lịch sử đơn; đơn của khách (ORD-02) cập nhật ngay.</p>
        </div>
      </div>

      <Modal
        open={returnOpen}
        onClose={() => setReturnOpen(false)}
        title={`Nhận hàng hoàn đơn ${orderCode(order)}?`}
        icon="alert"
        tone="warning"
        footer={
          <>
            <Button variant="secondary" onClick={() => setReturnOpen(false)}>
              Không
            </Button>
            <Button loading={sync.isPending} onClick={() => runEvent("RETURNED", { onSettled: () => setReturnOpen(false) })}>
              Xác nhận đã nhận hàng hoàn
            </Button>
          </>
        }
      >
        Chỉ xác nhận khi hàng đã thực sự về kho. Tồn kho sẽ được cộng lại
        {usesSepay ? "; đơn SePay đã thanh toán chuyển sang Chờ hoàn tiền." : "; thanh toán COD được hủy."}
      </Modal>
    </>
  );
}

/** Form hãng vận chuyển + mã vận đơn (API-70 tạo, API-84 sửa). */
function ShipmentForm({ initial, submitLabel, loading, onSubmit, onCancel }) {
  const [carrier, setCarrier] = useState(initial?.carrier || CARRIERS[0]);
  const [trackingNumber, setTrackingNumber] = useState(initial?.trackingNumber || "");
  const valid = carrier.trim() && trackingNumber.trim();
  const submit = (e) => {
    e.preventDefault();
    if (valid) onSubmit({ carrier: carrier.trim(), trackingNumber: trackingNumber.trim() });
  };
  return (
    <form className={styles.stack} onSubmit={submit}>
      <label className="body-sm" htmlFor="carrier">
        Đơn vị vận chuyển
      </label>
      <input id="carrier" className={styles.select} list="carrier-options" maxLength={80} value={carrier} onChange={(e) => setCarrier(e.target.value)} />
      <datalist id="carrier-options">
        {CARRIERS.map((c) => (
          <option key={c} value={c} />
        ))}
      </datalist>
      <label className="body-sm" htmlFor="tracking">
        Mã vận đơn
      </label>
      <input id="tracking" className={styles.select} maxLength={120} value={trackingNumber} onChange={(e) => setTrackingNumber(e.target.value)} placeholder="VD: GHN123456789" />
      <div style={{ display: "flex", gap: 8 }}>
        {onCancel && (
          <Button type="button" variant="secondary" onClick={onCancel}>
            Hủy
          </Button>
        )}
        <Button type="submit" block disabled={!valid} loading={loading}>
          {submitLabel}
        </Button>
      </div>
    </form>
  );
}
