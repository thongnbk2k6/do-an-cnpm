import { useMemo, useState } from "react";
import { useNavigate } from "react-router-dom";
import Icon from "../../../../components/ui/Icon/Icon";
import Button from "../../../../components/ui/Button/Button";
import Badge from "../../../../components/ui/Badge/Badge";
import { Pagination, Tabs } from "../../../../components/ui/misc/misc";
import { PageLoader } from "../../../../components/ui/Spinner/Spinner";
import { AdminPageHeader } from "../../../../components/layout/AdminLayout/AdminLayout";
import { formatDateTime, formatVnd, orderCode } from "../../../../utils/format";
import OrderStatusBadge from "../../../orders/components/OrderStatusBadge";
import { useAllAdminOrders, useReceiptConfirmations } from "../../hooks/useAdmin";
import styles from "../../components/admin.module.css";

const PAGE_SIZE = 10;
const TODO = ["CONFIRMED", "CANCEL_REQUESTED", "ON_HOLD", "PROCESSING", "READY_TO_SHIP", "DELIVERY_FAILED"];
/** Tab "Cần xử lý" = đơn đang chờ nhân viên làm bước tiếp theo. */
const TABS = [
  { value: "TODO", label: "Cần xử lý", match: (s) => TODO.includes(s) },
  { value: "PENDING_PAYMENT", label: "Chờ thanh toán", match: (s) => s === "PENDING_PAYMENT" },
  { value: "SHIPPING", label: "Đang giao", match: (s) => ["READY_TO_SHIP", "SHIPPING"].includes(s) },
  { value: "DONE", label: "Đã giao / Hoàn thành", match: (s) => ["DELIVERED", "COMPLETED"].includes(s) },
  { value: "RETURNED", label: "Hoàn hàng", match: (s) => ["DELIVERY_FAILED", "RETURNED", "REFUND_PENDING", "REFUNDED"].includes(s) },
  { value: "CANCELLED", label: "Đã hủy", match: (s) => s === "CANCELLED" },
  { value: "ALL", label: "Tất cả", match: () => true },
];
const NEXT_ACTION = {
  CONFIRMED: "Xác nhận & chuẩn bị hàng",
  CANCEL_REQUESTED: "Duyệt yêu cầu hủy",
  ON_HOLD: "Kiểm tra – đang tạm giữ",
  PROCESSING: "Đóng gói & tạo vận đơn",
  READY_TO_SHIP: "Bàn giao shipper",
  SHIPPING: "Chờ kết quả giao",
  DELIVERY_FAILED: "Giao lại hoặc nhận hàng hoàn",
  DELIVERED: "Chờ khách xác nhận",
  REFUND_PENDING: "Hoàn tiền cho khách",
  CANCELLED: "—",
};
const ALERT_STATUSES = ["CANCEL_REQUESTED", "ON_HOLD", "DELIVERY_FAILED"];

/** ADM-07 Đơn hàng (tab Cần xử lý). */
export default function OrdersPage() {
  const navigate = useNavigate();
  const [tab, setTab] = useState("TODO");
  const [keyword, setKeyword] = useState("");
  const [page, setPage] = useState(1);
  const { data, isLoading } = useAllAdminOrders();
  const { data: confirmations = [] } = useReceiptConfirmations();

  const all = useMemo(() => data?.items || [], [data]);
  const rows = useMemo(() => {
    const t = TABS.find((x) => x.value === tab);
    const k = keyword.toLowerCase();
    return all.filter((o) => t.match(o.status) && (!k || orderCode(o).toLowerCase().includes(k) || o.shippingAddress?.recipientName?.toLowerCase().includes(k) || o.shippingAddress?.phone?.includes(k)));
  }, [all, tab, keyword]);

  if (isLoading) return <PageLoader />;
  const paged = rows.slice((page - 1) * PAGE_SIZE, page * PAGE_SIZE);

  const exportCsv = () => {
    const csv = ["code,customer,phone,createdAt,total,status", ...rows.map((o) => [orderCode(o), `"${o.shippingAddress?.recipientName}"`, o.shippingAddress?.phone, o.createdAt, o.total, o.status].join(","))].join("\n");
    const a = document.createElement("a");
    a.href = URL.createObjectURL(new Blob([csv], { type: "text/csv" }));
    a.download = "orders.csv";
    a.click();
  };

  return (
    <>
      <AdminPageHeader title="Đơn hàng" actions={<Button variant="secondary" onClick={exportCsv}>Xuất CSV</Button>} />
      {confirmations.length > 0 && (
        <div className={styles.notice}>
          <Icon name="bell" size={16} />
          <div>
            <strong>Khách vừa xác nhận đã nhận hàng</strong>
            <ul>
              {confirmations.slice(0, 5).map((c) => (
                <li key={c.orderId}>
                  <button type="button" onClick={() => navigate(`/admin/orders/${c.orderId}`)}>
                    {c.recipientName} · {formatVnd(c.total)}
                  </button>{" "}
                  <span className="text-tertiary">{formatDateTime(c.confirmedAt)}</span>
                </li>
              ))}
            </ul>
          </div>
        </div>
      )}
      <Tabs
        value={tab}
        onChange={(v) => {
          setTab(v);
          setPage(1);
        }}
        items={TABS.map((t) => ({ value: t.value, label: t.label, count: all.filter((o) => t.match(o.status)).length }))}
      />
      <div className={styles.toolbar}>
        <div className={styles.search}>
          <Icon name="search" size={16} />
          <input value={keyword} onChange={(e) => {
            setKeyword(e.target.value);
            setPage(1);
          }} placeholder="Mã đơn, tên / SĐT khách..." />
        </div>
      </div>
      <div className={styles.tableWrap}>
        <table className={styles.table}>
          <thead>
            <tr>
              <th>Mã đơn</th>
              <th>Khách</th>
              <th>Thời gian</th>
              <th className={styles.right}>Tổng</th>
              <th>Phương thức thanh toán</th>
              <th>Trạng thái</th>
              <th>Việc cần làm</th>
            </tr>
          </thead>
          <tbody>
            {paged.map((o) => (
              <tr key={o.orderId} className={`${styles.clickable} ${ALERT_STATUSES.includes(o.status) ? styles.alert : ""}`} onClick={() => navigate(`/admin/orders/${o.orderId}`)}>
                <td>
                  <strong>{orderCode(o)}</strong>
                </td>
                <td>{o.shippingAddress?.recipientName}</td>
                <td>{formatDateTime(o.createdAt)}</td>
                <td className={styles.right}>{formatVnd(o.total)}</td>
                <td>
                  <Badge status="neutral">{o.paymentMethod === "SEPAY" ? "SePay" : o.paymentMethod}</Badge>
                </td>
                <td>
                  <OrderStatusBadge status={o.status} />
                </td>
                <td>{NEXT_ACTION[o.status] ?? "—"}</td>
              </tr>
            ))}
            {!paged.length && (
              <tr>
                <td colSpan={7} className="text-tertiary" style={{ textAlign: "center", padding: 32 }}>
                  Không có đơn nào.
                </td>
              </tr>
            )}
          </tbody>
        </table>
      </div>
      <div className={styles.footer}>
        <span className="caption">Tab “Cần xử lý” = đơn đang chờ nhân viên làm bước tiếp theo (xác nhận, đóng gói, bàn giao, giao lại). Bấm 1 dòng → chi tiết.</span>
        <Pagination page={page} totalPages={Math.ceil(rows.length / PAGE_SIZE)} onChange={setPage} />
      </div>
    </>
  );
}
