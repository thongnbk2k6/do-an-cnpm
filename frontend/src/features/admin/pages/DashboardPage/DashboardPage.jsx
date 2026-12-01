import { useMemo, useState } from "react";
import { Link, Navigate } from "react-router-dom";
import Button from "../../../../components/ui/Button/Button";
import Badge from "../../../../components/ui/Badge/Badge";
import { Card, EmptyState } from "../../../../components/ui/misc/misc";
import { AdminPageHeader } from "../../../../components/layout/AdminLayout/AdminLayout";
import { useAuth } from "../../../auth/AuthContext";
import { formatVnd, orderCode } from "../../../../utils/format";
import { ORDER_STATUS } from "../../../../utils/constants";
import OrderStatusBadge from "../../../orders/components/OrderStatusBadge";
import StatTile from "../../components/StatTile";
import { isoDate, useAdminOrders, useInventoryReport, useSalesReport } from "../../hooks/useAdmin";
import styles from "../../components/admin.module.css";

const RANGES = [7, 30, 90];
const CONFIRMED_SALE_STATUSES = new Set([
  "CONFIRMED", "PROCESSING", "ON_HOLD", "READY_TO_SHIP", "SHIPPING", "DELIVERY_FAILED", "DELIVERED", "COMPLETED",
]);

/** ADM-01 Dashboard (Owner) + ADM-10 Reports. Staff vào thẳng Đơn hàng. */
export default function DashboardPage() {
  const { isOwner } = useAuth();
  const [days, setDays] = useState(7);
  const range = useMemo(() => ({ from: isoDate(new Date(Date.now() - days * 864e5)), to: isoDate(new Date()) }), [days]);
  const sales = useSalesReport(range);
  const lowStock = useInventoryReport({ threshold: 5, size: 5 });
  const orders = useAdminOrders({ page: 0, size: 100 });

  const allOrders = useMemo(() => orders.data?.items || [], [orders.data]);
  const recent = allOrders.slice(0, 5);
  const orderValue = (sales.data || []).filter((r) => CONFIRMED_SALE_STATUSES.has(r.status)).reduce((s, r) => s + r.orderValue, 0);
  const count = (sales.data || []).reduce((s, r) => s + r.orderCount, 0);
  const pending = allOrders.filter((o) => ["CONFIRMED", "CANCEL_REQUESTED", "ON_HOLD"].includes(o.status)).length;

  /** Giá trị đơn đã xác nhận theo ngày (tính từ danh sách đơn). */
  const byDay = useMemo(() => {
    const n = Math.min(days, 14);
    const list = Array.from({ length: n }, (_, i) => {
      const d = new Date(Date.now() - (n - 1 - i) * 864e5);
      return { key: isoDate(d), label: d.getDate(), value: 0 };
    });
    allOrders.forEach((o) => {
      if (!CONFIRMED_SALE_STATUSES.has(o.status)) return;
      const slot = list.find((x) => x.key === o.createdAt.slice(0, 10));
      if (slot) slot.value += o.total;
    });
    return list;
  }, [allOrders, days]);
  const max = Math.max(...byDay.map((d) => d.value), 1);

  if (!isOwner) return <Navigate to="/admin/orders" replace />;

  return (
    <>
      <AdminPageHeader
        title="Dashboard"
        actions={
          <>
            <select className={styles.select} value={days} onChange={(e) => setDays(Number(e.target.value))}>
              {RANGES.map((r) => (
                <option key={r} value={r}>
                  {r} ngày qua
                </option>
              ))}
            </select>
            <Button variant="secondary" onClick={() => window.print()}>
              Xuất báo cáo
            </Button>
          </>
        }
      />
      <div className={styles.stats}>
        <StatTile label={`Giá trị đơn đã xác nhận (${days} ngày)`} value={formatVnd(orderValue)} />
        <StatTile label="Đơn hàng mới" value={count} delta={`${days} ngày gần đây`} />
        <StatTile label="Đơn cần xử lý" value={pending} delta="Chờ xác nhận / duyệt hủy" warn={pending > 0} />
        <StatTile label="Sắp hết hàng" value={`${lowStock.data?.totalItems ?? 0} SKU`} delta="Ngưỡng ≤ 5 sản phẩm" warn />
      </div>

      <div className={styles.row2}>
        <Card>
          <div className={styles.cardHead}>
            <h2 className="h3">Giá trị đơn đã xác nhận theo ngày</h2>
          </div>
          {orderValue === 0 ? (
            <EmptyState icon="calendar" title="Chưa có đơn hàng đã xác nhận trong khoảng thời gian này." />
          ) : (
            <div className={styles.bars}>
              {byDay.map((d) => (
                <div key={d.key} className={styles.bar} title={formatVnd(d.value)}>
                  <span style={{ height: `${(d.value / max) * 100}%` }} />
                  <span>{d.label}</span>
                </div>
              ))}
            </div>
          )}
        </Card>
        <Card>
          <div className={styles.cardHead}>
            <h2 className="h3">Đơn theo trạng thái</h2>
          </div>
          <div className={styles.meters}>
            {(sales.data || []).map((r) => (
              <div key={r.status} className={styles.meterRow}>
                <div>
                  <span>{ORDER_STATUS[r.status]?.label || r.status}</span>
                  <strong>{r.orderCount}</strong>
                </div>
                <div className={styles.track}>
                  <div className={styles.fill} style={{ width: `${(r.orderCount / Math.max(count, 1)) * 100}%` }} />
                </div>
              </div>
            ))}
            {!sales.data?.length && <p className="body-sm text-tertiary">Chưa có đơn.</p>}
          </div>
        </Card>
      </div>

      <div className={styles.row2eq}>
        <Card>
          <div className={styles.cardHead}>
            <h2 className="h3">Cảnh báo tồn kho</h2>
            <Link to="/admin/inventory">Xem Tồn kho →</Link>
          </div>
          <table className={styles.table}>
            <thead>
              <tr>
                <th>SKU</th>
                <th>Sản phẩm</th>
                <th>Tồn</th>
                <th>Trạng thái</th>
              </tr>
            </thead>
            <tbody>
              {(lowStock.data?.items || []).map((p) => (
                <tr key={p.id}>
                  <td className={styles.mono}>{p.sku}</td>
                  <td>{p.name}</td>
                  <td>{p.availableQuantity}</td>
                  <td>{p.availableQuantity === 0 ? <Badge status="error">Hết hàng</Badge> : <Badge status="warning">Sắp hết</Badge>}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </Card>
        <Card>
          <div className={styles.cardHead}>
            <h2 className="h3">Đơn hàng gần đây</h2>
            <Link to="/admin/orders">Xem Đơn hàng →</Link>
          </div>
          <table className={styles.table}>
            <thead>
              <tr>
                <th>Mã đơn</th>
                <th>Khách</th>
                <th>Tổng</th>
                <th>Trạng thái</th>
              </tr>
            </thead>
            <tbody>
              {recent.map((o) => (
                <tr key={o.orderId}>
                  <td>
                    <Link to={`/admin/orders/${o.orderId}`}>{orderCode(o)}</Link>
                  </td>
                  <td>{o.shippingAddress?.recipientName}</td>
                  <td>{formatVnd(o.total)}</td>
                  <td>
                    <OrderStatusBadge status={o.status} />
                  </td>
                </tr>
              ))}
              {!recent.length && (
                <tr>
                  <td colSpan={4} className="text-tertiary">
                    Chưa có đơn hàng.
                  </td>
                </tr>
              )}
            </tbody>
          </table>
        </Card>
      </div>
      <p className="caption text-tertiary">Staff không thấy Dashboard/Reports (chỉ Owner) → Staff đăng nhập vào thẳng Đơn hàng.</p>
    </>
  );
}
