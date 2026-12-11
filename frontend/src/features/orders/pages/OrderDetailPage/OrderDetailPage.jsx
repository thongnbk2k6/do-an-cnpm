import { useState } from "react";
import { useParams } from "react-router-dom";
import Icon from "../../../../components/ui/Icon/Icon";
import Button from "../../../../components/ui/Button/Button";
import Checkbox from "../../../../components/ui/Checkbox/Checkbox";
import Modal from "../../../../components/ui/Modal/Modal";
import { Alert, Card, ProductImage } from "../../../../components/ui/misc/misc";
import { PageLoader } from "../../../../components/ui/Spinner/Spinner";
import { useToast } from "../../../../components/ui/Toast/ToastContext";
import { formatAddress } from "../../../account/components/AddressForm/AddressForm";
import { formatDateTime, formatVnd, orderCode } from "../../../../utils/format";
import OrderStatusBadge from "../../components/OrderStatusBadge";
import SepayOrderActions from "../../components/SepayOrderActions";
import { TIMELINE, canCancel, timelineIndex, timelineTime, useCancelOrder, useConfirmReceipt, useMyOrder, useSepayOrderExpired } from "../../hooks/useOrders";
import { AUTO_COMPLETE_DAYS, SHIPMENT_STATUS } from "../../../../utils/constants";
import { paymentMethodLabel, paymentStatus } from "../../paymentStatus";
import { useAllProducts } from "../../../catalog/hooks/useCatalog";
import styles from "../orders.module.css";

/** Dòng mô tả thêm trong nhật ký giao hàng theo trạng thái hiện tại. */
const STATUS_LOG = {
  PROCESSING: "Cửa hàng đang chuẩn bị và đóng gói hàng.",
  READY_TO_SHIP: "Đơn đã có vận đơn, đang chờ shipper đến lấy hàng.",
  SHIPPING: "Shipper đang giao hàng tới bạn.",
  DELIVERY_FAILED: "Giao hàng chưa thành công – cửa hàng sẽ liên hệ để hẹn giao lại.",
  DELIVERED: "Đơn hàng đã được giao.",
  COMPLETED: "Đơn hàng đã hoàn thành. Cảm ơn bạn đã mua sắm!",
};

const REASONS = ["Muốn đổi cấu hình / sản phẩm khác", "Tìm được giá tốt hơn", "Đặt nhầm / trùng đơn", "Thời gian giao quá lâu", "Lý do khác"];

/** ORD-02 Chi tiết đơn (Shipping / Cancel modal / Cancelled). */
export default function OrderDetailPage() {
  const { data: products = [] } = useAllProducts();
  const { orderId } = useParams();
  const { data: order, error, isFetching, isLoading, refetch } = useMyOrder(orderId);
  const cancel = useCancelOrder();
  const confirmReceipt = useConfirmReceipt();
  const toast = useToast();
  const [open, setOpen] = useState(false);
  const [reason, setReason] = useState(REASONS[0]);
  const [note, setNote] = useState("");
  const expired = useSepayOrderExpired(order);

  if (isLoading) return <PageLoader />;
  if (!order || error?.status === 404 || error?.status === 403) {
    return <Alert tone="error" title="Không thể tải đơn hàng" action={<Button to="/account/orders">Xem đơn hàng của tôi</Button>} />;
  }
  const step = timelineIndex(order.status);
  const returned = order.shipment?.status === "RETURNED";
  const closed = ["CANCELLED", "REFUND_PENDING", "REFUNDED", "RETURNED"].includes(order.status);
  const payment = paymentStatus(order);
  const pendingSepay = order.paymentMethod === "SEPAY" && order.status === "PENDING_PAYMENT" && !expired;
  const subtotal = order.items.reduce((s, i) => s + i.unitPrice * i.quantity, 0);

  return (
    <>
      <div className={styles.detailHead}>
        <div>
          <div className={styles.title}>
            <h1 className="h1">Đơn {orderCode(order)}</h1>
            <OrderStatusBadge status={expired ? "EXPIRED" : order.status} />
          </div>
          <p className="body-sm text-secondary">
            Đặt lúc {formatDateTime(order.createdAt)} · {paymentMethodLabel(order.paymentMethod)}
          </p>
        </div>
        <div className={styles.headActions}>
          {pendingSepay && order.payment?.paymentId && <SepayOrderActions order={order} />}
          {order.status === "DELIVERED" && (
            <Button icon="check" loading={confirmReceipt.isPending} onClick={() => confirmReceipt.mutate(order.orderId)}>
              Đã nhận hàng
            </Button>
          )}
          <Button variant="secondary" onClick={() => toast.info("Hotline hỗ trợ: 1900.xxxx", { description: `Cung cấp mã đơn ${orderCode(order)} khi liên hệ.` })}>
            Liên hệ hỗ trợ
          </Button>
          {order.paymentMethod !== "SEPAY" && (
            <Button variant="ghost" disabled={!canCancel(order.status)} onClick={() => setOpen(true)}>
              Hủy đơn
            </Button>
          )}
        </div>
      </div>

      {expired ? (
        <Alert tone="warning" title="Đã hết hạn thanh toán" action={<Button size="sm" to="/products">Đặt đơn mới</Button>}>
          Bạn có thể đặt lại để kiểm tra giá và tồn kho hiện tại.
        </Alert>
      ) : order.status === "PENDING_PAYMENT" ? (
        <Alert tone="warning" title="Chờ thanh toán" action={
          <Button
            iconOnly
            variant="secondary"
            icon="refresh"
            aria-label="Làm mới trạng thái thanh toán"
            title="Làm mới trạng thái thanh toán"
            loading={isFetching}
            onClick={() => refetch()}
          />
        }>
          {error ? "Chưa thể cập nhật trạng thái mới nhất của đơn hàng." : `Giữ hàng đến ${formatDateTime(order.reservedUntil)}.`}
        </Alert>
      ) : closed ? (
        <Alert
          tone={order.status === "CANCELLED" ? "error" : returned ? "warning" : payment.tone}
          title={returned ? "Đơn hàng đã được hoàn về cửa hàng" : "Đơn hàng đã hủy"}
        >
          {returned && "Giao hàng không thành công nên hàng đã được trả về cửa hàng. "}
          {order.cancelReason && `Lý do: ${order.cancelReason}. `}{order.paymentMethod === "SEPAY" && payment.label}
        </Alert>
      ) : order.status === "CANCEL_REQUESTED" ? (
        <Alert tone="warning" title="Đang chờ cửa hàng duyệt yêu cầu hủy">
          Đơn đang được xử lý nên cần nhân viên xác nhận trước khi hủy.
        </Alert>
      ) : (
        <Card className={styles.tracking}>
          <div className={styles.trackHead}>
            <Icon name="truck" size={20} />
            <h2 className="h3">Theo dõi giao hàng</h2>
            <span className={styles.carrier}>
              {order.shipment ? `${order.shipment.carrier} · ${order.shipment.trackingNumber}` : `Mã đơn: ${orderCode(order)}`}
            </span>
          </div>
          <ol className={styles.timeline}>
            {TIMELINE.map((t, i) => {
              const at = timelineTime(order, i);
              const done = i < step || (i === step && order.status === "COMPLETED");
              return (
                <li key={t} className={done ? styles.done : i === step ? styles.current : ""}>
                  <span className={styles.dot}>{done && <Icon name="check" size={14} />}</span>
                  {t}
                  <span className="caption text-tertiary">{i <= step && at ? formatDateTime(at) : i === step ? "Hiện tại" : ""}</span>
                </li>
              );
            })}
          </ol>
          <div className={styles.log}>
            {formatDateTime(order.createdAt)} – Đơn hàng đã được tạo và xác nhận tự động.
            {STATUS_LOG[order.status] && (
              <>
                <br />
                {STATUS_LOG[order.status]}
              </>
            )}
            {order.shipment && (
              <>
                <br />
                Vận đơn {order.shipment.carrier} {order.shipment.trackingNumber}: {SHIPMENT_STATUS[order.shipment.status] || order.shipment.status}.
              </>
            )}
            {order.status === "DELIVERED" && (
              <>
                <br />
                Bấm “Đã nhận hàng” khi bạn đã nhận đủ hàng. Đơn sẽ tự hoàn thành sau {AUTO_COMPLETE_DAYS} ngày kể từ khi giao.
              </>
            )}
          </div>
        </Card>
      )}

      <div className={styles.grid}>
        <Card>
          <h2 className="h3" style={{ marginBottom: 12 }}>
            Sản phẩm
          </h2>
          <div className={styles.items}>
            {order.items.map((i) => (
              <div key={i.productId} className={styles.item}>
                <ProductImage src={products.find((p) => p.id === i.productId)?.imageUrl} productId={i.productId} alt={i.productName} size={36} iconSize={18} />
                <span>
                  {i.productName} ×{i.quantity}
                </span>
                <strong>{formatVnd(i.unitPrice * i.quantity)}</strong>
              </div>
            ))}
          </div>
        </Card>
        <div className={styles.side}>
          <div className={styles.box}>
            <strong>Thanh toán</strong>
            <dl>
              <dt>Trạng thái</dt>
              <dd>{expired ? "Đã hết hạn thanh toán" : payment.label}</dd>
              <dt>Tạm tính</dt>
              <dd>{formatVnd(subtotal)}</dd>
              <dt>Phí giao</dt>
              <dd>Miễn phí</dd>
              <dt>Tổng</dt>
              <dd>
                <strong>{formatVnd(order.total)}</strong>
              </dd>
              {order.refund && (
                <>
                  <dt>Hoàn tiền</dt>
                  <dd>{formatVnd(order.refund.amount)} · {order.refund.status === "SUCCESS" ? "Đã chuyển khoản" : "Đang chờ cửa hàng chuyển khoản"}</dd>
                  {order.refund.evidenceRef && (<><dt>Mã giao dịch</dt><dd className="mono">{order.refund.evidenceRef}</dd></>)}
                  {order.refund.completedAt && (<><dt>Ngày hoàn</dt><dd>{formatDateTime(order.refund.completedAt)}</dd></>)}
                </>
              )}
            </dl>
          </div>
          <div className={styles.box}>
            <strong>Giao tới</strong>
            <span>
              {order.shippingAddress.recipientName} · {order.shippingAddress.phone}
            </span>
            <span className="text-secondary">{formatAddress(order.shippingAddress)}</span>
          </div>
          <p className="caption text-tertiary">
            <Icon name="help" size={14} style={{ display: "inline", verticalAlign: "-3px" }} /> Có vấn đề với đơn? Liên hệ hỗ trợ kèm mã đơn.
          </p>
        </div>
      </div>

      <Modal
        open={open}
        onClose={() => setOpen(false)}
        title={`Hủy đơn ${orderCode(order)}?`}
        icon="alert"
        tone="warning"
        footer={
          <>
            <Button variant="secondary" onClick={() => setOpen(false)}>
              Giữ đơn
            </Button>
            <Button
              variant="danger"
              loading={cancel.isPending}
              onClick={() => cancel.mutate({ id: order.orderId, reason: reason === "Lý do khác" ? note || reason : reason }, { onSuccess: () => setOpen(false) })}
            >
              Xác nhận hủy
            </Button>
          </>
        }
      >
        <p>{order.status === "PROCESSING" ? "Đơn đang được xử lý – yêu cầu hủy cần cửa hàng duyệt." : "Đơn sẽ được hủy ngay và sản phẩm hoàn về kho."}</p>
        <div className={styles.reasons}>
          {REASONS.map((r) => (
            <Checkbox key={r} type="radio" name="reason" label={r} checked={reason === r} onChange={() => setReason(r)} />
          ))}
        </div>
        {reason === "Lý do khác" && <textarea className={styles.textarea} value={note} onChange={(e) => setNote(e.target.value)} placeholder="Mô tả lý do..." />}
      </Modal>
    </>
  );
}
