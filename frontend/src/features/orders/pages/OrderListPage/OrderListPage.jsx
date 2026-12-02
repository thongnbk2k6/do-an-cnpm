import { useMemo, useState } from "react";
import Icon from "../../../../components/ui/Icon/Icon";
import Button from "../../../../components/ui/Button/Button";
import Badge from "../../../../components/ui/Badge/Badge";
import { Card, EmptyState, Pagination, ProductImage, Tabs } from "../../../../components/ui/misc/misc";
import { PageLoader } from "../../../../components/ui/Spinner/Spinner";
import { formatDate, formatVnd, orderCode } from "../../../../utils/format";
import OrderStatusBadge from "../../components/OrderStatusBadge";
import { useMyOrders } from "../../hooks/useOrders";
import { useAllProducts } from "../../../catalog/hooks/useCatalog";
import styles from "../orders.module.css";

const PAGE_SIZE = 5;
/** Mỗi tab gom một hoặc nhiều OrderStatus backend; ALL = không lọc. */
const TABS = [
  { value: "ALL", label: "Tất cả" },
  { value: "PENDING_PAYMENT", label: "Chờ thanh toán", statuses: ["PENDING_PAYMENT"] },
  { value: "PROCESSING", label: "Đang xử lý", statuses: ["CONFIRMED", "ON_HOLD", "PROCESSING", "CANCEL_REQUESTED"] },
  { value: "SHIPPING", label: "Đang giao", statuses: ["READY_TO_SHIP", "SHIPPING", "DELIVERY_FAILED"] },
  { value: "DONE", label: "Đã giao", statuses: ["DELIVERED", "COMPLETED"] },
  { value: "CANCELLED", label: "Đã hủy / Hoàn", statuses: ["CANCELLED", "RETURNED", "REFUND_PENDING", "REFUNDED"] },
];
function inTab(tab, status) {
  const statuses = TABS.find((t) => t.value === tab)?.statuses;
  return !statuses || statuses.includes(status);
}
const RANGES = [
  { value: 30, label: "30 ngày gần đây" },
  { value: 90, label: "3 tháng gần đây" },
  { value: 365, label: "12 tháng gần đây" },
  { value: 0, label: "Tất cả thời gian" },
];

/** ORD-01 Đơn hàng của tôi. */
export default function OrderListPage() {
  const { data: products = [] } = useAllProducts();
  const { data: orders = [], isLoading } = useMyOrders();
  const [tab, setTab] = useState("ALL");
  const [keyword, setKeyword] = useState("");
  const [range, setRange] = useState(90);
  const [page, setPage] = useState(1);

  const filtered = useMemo(() => {
    const since = range ? Date.now() - range * 864e5 : 0;
    return orders.filter(
      (o) => inTab(tab, o.status) && new Date(o.createdAt).getTime() >= since && (!keyword || orderCode(o).toLowerCase().includes(keyword.toLowerCase()) || o.items.some((i) => i.productName.toLowerCase().includes(keyword.toLowerCase())))
    );
  }, [orders, tab, keyword, range]);

  if (isLoading) return <PageLoader />;
  const count = (tabValue) => orders.filter((o) => inTab(tabValue, o.status)).length;
  const paged = filtered.slice((page - 1) * PAGE_SIZE, page * PAGE_SIZE);

  return (
    <>
      <h1 className="h1">Đơn hàng của tôi</h1>
      <Tabs
        value={tab}
        onChange={(v) => {
          setTab(v);
          setPage(1);
        }}
        items={TABS.map((t) => ({ ...t, label: `${t.label} (${count(t.value)})` }))}
      />
      <div className={styles.toolbar}>
        <div className={styles.search}>
          <Icon name="search" size={16} />
          <input value={keyword} onChange={(e) => setKeyword(e.target.value)} placeholder="Tìm theo mã đơn, sản phẩm..." />
        </div>
        <label className={styles.range}>
          <Icon name="calendar" size={16} />
          <select value={range} onChange={(e) => setRange(Number(e.target.value))}>
            {RANGES.map((r) => (
              <option key={r.value} value={r.value}>
                {r.label}
              </option>
            ))}
          </select>
        </label>
      </div>

      {paged.length === 0 ? (
        <Card>
          <EmptyState icon="truck" title="Chưa có đơn hàng" description="Các đơn hàng bạn đặt sẽ hiển thị tại đây." action={<Button to="/products">Mua sắm ngay</Button>} />
        </Card>
      ) : (
        <div className={styles.list}>
          {paged.map((o) => {
            const first = o.items[0];
            const more = o.items.length - 1;
            return (
              <Card key={o.orderId} padding="md" className={styles.orderCard}>
                <div className={styles.orderHead}>
                  <strong>{orderCode(o)}</strong>
                  <span className="caption text-tertiary">· {formatDate(o.createdAt)}</span>
                  <span className={styles.badges}>
                    <Badge status="neutral" icon={false}>
                      {o.paymentMethod === "SEPAY" ? "SePay" : o.paymentMethod}
                    </Badge>
                    <OrderStatusBadge status={o.status} />
                  </span>
                </div>
                <div className={styles.orderBody}>
                  <ProductImage src={products.find((p) => p.id === first?.productId)?.imageUrl} productId={first?.productId} alt={first?.productName} size={40} iconSize={20} />
                  <span className={styles.orderName}>
                    {first?.productName}
                    {more > 0 && ` + ${more} sản phẩm`}
                  </span>
                  <strong>{formatVnd(o.total)}</strong>
                  <Button variant="secondary" to={`/account/orders/${o.orderId}`}>
                    Xem chi tiết
                  </Button>
                </div>
              </Card>
            );
          })}
        </div>
      )}
      <Pagination page={page} totalPages={Math.ceil(filtered.length / PAGE_SIZE)} onChange={setPage} />
    </>
  );
}
