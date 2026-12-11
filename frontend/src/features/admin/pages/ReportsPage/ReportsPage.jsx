import { useMemo, useState } from "react";
import { Navigate } from "react-router-dom";
import Badge from "../../../../components/ui/Badge/Badge";
import Button from "../../../../components/ui/Button/Button";
import Input from "../../../../components/ui/Input/Input";
import { Card, EmptyState, Pagination } from "../../../../components/ui/misc/misc";
import { PageLoader } from "../../../../components/ui/Spinner/Spinner";
import { AdminPageHeader } from "../../../../components/layout/AdminLayout/AdminLayout";
import { useAuth } from "../../../auth/AuthContext";
import { formatVnd } from "../../../../utils/format";
import { ORDER_STATUS } from "../../../../utils/constants";
import StatTile from "../../components/StatTile";
import { isoDate, useInventoryReport, useSalesReport } from "../../hooks/useAdmin";
import styles from "../../components/admin.module.css";

/** Trạng thái được tính vào doanh số (đơn đã xác nhận, chưa hủy / hoàn). Giống Dashboard. */
const SALE_STATUSES = new Set(["CONFIRMED", "PROCESSING", "ON_HOLD", "READY_TO_SHIP", "SHIPPING", "DELIVERY_FAILED", "DELIVERED", "COMPLETED"]);

/** Tải CSV (UC-10 A1: xuất báo cáo). Thêm BOM để Excel đọc đúng tiếng Việt. */
function downloadCsv(name, header, rows) {
  const esc = (v) => `"${String(v ?? "").replace(/"/g, '""')}"`;
  const csv = [header, ...rows].map((r) => r.map(esc).join(",")).join("\r\n");
  const url = URL.createObjectURL(new Blob(["\ufeff" + csv], { type: "text/csv;charset=utf-8" }));
  const a = document.createElement("a");
  a.href = url;
  a.download = name;
  a.click();
  URL.revokeObjectURL(url);
}

/** ADM-10 Báo cáo (Owner, UC-10): doanh số theo trạng thái trong khoảng ngày + tồn kho thấp theo ngưỡng. */
export default function ReportsPage() {
  const { isOwner } = useAuth();
  const [range, setRange] = useState({ from: isoDate(new Date(Date.now() - 30 * 864e5)), to: isoDate(new Date()) });
  const [threshold, setThreshold] = useState(5);
  const [page, setPage] = useState(0);
  const validRange = range.from && range.to && range.from <= range.to;
  const sales = useSalesReport(validRange ? range : { from: range.from, to: range.from });
  const inventory = useInventoryReport({ threshold, page, size: 20 });

  const rows = useMemo(() => sales.data || [], [sales.data]);
  const totals = useMemo(() => {
    const confirmed = rows.filter((r) => SALE_STATUSES.has(r.status));
    return {
      orders: rows.reduce((s, r) => s + r.orderCount, 0),
      confirmedOrders: confirmed.reduce((s, r) => s + r.orderCount, 0),
      revenue: confirmed.reduce((s, r) => s + r.orderValue, 0),
      cancelled: rows.filter((r) => ["CANCELLED", "REFUNDED", "RETURNED"].includes(r.status)).reduce((s, r) => s + r.orderCount, 0),
    };
  }, [rows]);

  if (!isOwner) return <Navigate to="/admin/orders" replace />;

  const exportSales = () =>
    downloadCsv(`doanh-so_${range.from}_${range.to}.csv`, ["Trạng thái", "Số đơn", "Giá trị (VND)", "Tính vào doanh số"],
      rows.map((r) => [ORDER_STATUS[r.status]?.label || r.status, r.orderCount, r.orderValue, SALE_STATUSES.has(r.status) ? "Có" : "Không"]));
  const exportInventory = () =>
    downloadCsv(`ton-kho-thap_nguong-${threshold}.csv`, ["SKU", "Sản phẩm", "Danh mục", "Có thể bán", "Giá (VND)"],
      (inventory.data?.items || []).map((p) => [p.sku, p.name, p.category?.name || p.category?.code || "", p.availableQuantity, p.price]));

  return (
    <>
      <AdminPageHeader title="Báo cáo" description="Doanh số theo trạng thái đơn và sản phẩm sắp hết hàng. Số liệu tính tại thời điểm xem." />

      <Card>
        <div className={styles.cardHead}>
          <h2 className="h3">Doanh số</h2>
          <div style={{ display: "flex", gap: 8, alignItems: "flex-end", flexWrap: "wrap" }}>
            <Input label="Từ ngày" type="date" value={range.from} max={range.to} onChange={(e) => setRange({ ...range, from: e.target.value })} />
            <Input label="Đến ngày" type="date" value={range.to} min={range.from} onChange={(e) => setRange({ ...range, to: e.target.value })} />
            <Button variant="secondary" onClick={exportSales} disabled={!rows.length}>
              Xuất CSV
            </Button>
          </div>
        </div>
        {!validRange && <p className="body-sm" style={{ color: "var(--color-error, #dc2626)" }}>Ngày bắt đầu phải trước ngày kết thúc.</p>}
        {sales.isLoading ? (
          <PageLoader />
        ) : (
          <>
            <div className={styles.stats}>
              <StatTile label="Doanh số (đơn đã xác nhận)" value={formatVnd(totals.revenue)} />
              <StatTile label="Đơn đã xác nhận" value={totals.confirmedOrders} delta={`trên tổng ${totals.orders} đơn`} />
              <StatTile label="Giá trị trung bình / đơn" value={formatVnd(totals.confirmedOrders ? Math.round(totals.revenue / totals.confirmedOrders) : 0)} />
              <StatTile label="Hủy / hoàn" value={totals.cancelled} warn={totals.cancelled > 0} />
            </div>
            {rows.length ? (
              <table className={styles.table}>
                <thead>
                  <tr>
                    <th>Trạng thái</th>
                    <th>Số đơn</th>
                    <th>Giá trị</th>
                    <th>Tỷ lệ số đơn</th>
                  </tr>
                </thead>
                <tbody>
                  {rows.map((r) => (
                    <tr key={r.status}>
                      <td>
                        {ORDER_STATUS[r.status]?.label || r.status}
                        {!SALE_STATUSES.has(r.status) && <span className="caption text-tertiary"> · không tính doanh số</span>}
                      </td>
                      <td>{r.orderCount}</td>
                      <td>{formatVnd(r.orderValue)}</td>
                      <td>{Math.round((r.orderCount / Math.max(totals.orders, 1)) * 100)}%</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            ) : (
              <EmptyState icon="calendar" title="Không có đơn hàng trong khoảng thời gian này." />
            )}
          </>
        )}
      </Card>

      <Card>
        <div className={styles.cardHead}>
          <h2 className="h3">Tồn kho thấp</h2>
          <div style={{ display: "flex", gap: 8, alignItems: "flex-end" }}>
            <Input label="Ngưỡng (≤)" type="number" min={0} value={threshold} onChange={(e) => { setThreshold(Math.max(0, Number(e.target.value) || 0)); setPage(0); }} />
            <Button variant="secondary" onClick={exportInventory} disabled={!inventory.data?.items?.length}>
              Xuất CSV
            </Button>
          </div>
        </div>
        {inventory.isLoading ? (
          <PageLoader />
        ) : inventory.data?.items?.length ? (
          <>
            <p className="body-sm text-secondary">{inventory.data.totalItems} sản phẩm có số lượng có thể bán ≤ {threshold}.</p>
            <table className={styles.table}>
              <thead>
                <tr>
                  <th>SKU</th>
                  <th>Sản phẩm</th>
                  <th>Có thể bán</th>
                  <th>Giá</th>
                  <th>Trạng thái</th>
                </tr>
              </thead>
              <tbody>
                {inventory.data.items.map((p) => (
                  <tr key={p.id}>
                    <td className={styles.mono}>{p.sku}</td>
                    <td>{p.name}</td>
                    <td>{p.availableQuantity}</td>
                    <td>{formatVnd(p.price)}</td>
                    <td>{p.availableQuantity === 0 ? <Badge status="error">Hết hàng</Badge> : <Badge status="warning">Sắp hết</Badge>}</td>
                  </tr>
                ))}
              </tbody>
            </table>
            <Pagination page={page + 1} totalPages={Math.ceil(inventory.data.totalItems / 20)} onChange={(p) => setPage(p - 1)} />
          </>
        ) : (
          <EmptyState icon="check" title={`Không có sản phẩm nào ≤ ${threshold}.`} />
        )}
      </Card>
    </>
  );
}
