import { useState } from "react";
import { Link, Navigate, useParams } from "react-router-dom";
import { useAuth } from "../../auth/AuthContext";
import { AdminPageHeader } from "../../../components/layout/AdminLayout/AdminLayout";
import { PageLoader } from "../../../components/ui/Spinner/Spinner";
import Button from "../../../components/ui/Button/Button";
import Badge from "../../../components/ui/Badge/Badge";
import Modal from "../../../components/ui/Modal/Modal";
import { useToast } from "../../../components/ui/Toast/ToastContext";
import { formatVnd } from "../../../utils/format";
import { Countdown, FlashSaleBanner } from "../components/FlashSale";
import { saleApi, useSaleAccess, useSaleChanged, useSaleDetail, useSaleList } from "./useAdminFlashSales";
import { phases, when } from "./saleForm";
import SaleEditor from "./SaleEditor";
import common from "../../admin/components/admin.module.css";
import styles from "./adminSale.module.css";

const base = "/admin/flash-sales";
const tone = { LIVE: "success", SCHEDULED: "info", CANCELLED: "error" };
function Phase({ sale }) {
  return <Badge icon={false} status={tone[sale.phase] || "neutral"}>{phases[sale.phase]}</Badge>;
}

function List() {
  const [status, setStatus] = useState("");
  const { data = [], isLoading, error } = useSaleList(status);
  return <>
    <AdminPageHeader title="Flash sale" actions={<Button to={base + "/new"} icon="plus">Tạo chiến dịch</Button>} />
    <div className={styles.tabs} aria-label="Lọc trạng thái">
      {Object.entries({ "": "Tất cả", ...phases }).map(([value, label]) =>
        <button key={value} type="button" aria-pressed={value === status} onClick={() => setStatus(value)}>{label}</button>)}
    </div>
    {isLoading ? <PageLoader /> : error ? <p role="alert">{error.message}</p> : !data.length ?
      <p className={styles.card}>Chưa có chiến dịch trong danh sách này.</p> :
      <div className={common.tableWrap}><table className={common.table}>
        <thead><tr>{["Chiến dịch", "Trạng thái", "Thời gian (VN)", "Suất đã dùng", "Doanh thu"].map(h => <th key={h}>{h}</th>)}</tr></thead>
        <tbody>{data.map(s => <tr key={s.id}>
          <td><Link className={styles.name} to={base + "/" + s.id}>{s.name}</Link><small>{s.productCount} sản phẩm</small></td>
          <td><Phase sale={s} />{s.phase === "LIVE" && <div><Countdown endsAt={s.endsAt} /></div>}</td>
          <td>{when(s.startsAt)}<small>đến {when(s.endsAt)}</small></td>
          <td>{s.sold} / {s.quota}<progress className={styles.progress} value={s.sold} max={s.quota || 1} /></td>
          <td>{formatVnd(s.revenue)}</td></tr>)}</tbody>
      </table></div>}
  </>;
}

function PublishedSale({ data }) {
  const s = data.campaign;
  const { id } = s;
  const [confirm, setConfirm] = useState(null);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  const toast = useToast();
  const changed = useSaleChanged();
  const action = s.phase === "LIVE" ? "end" : s.phase === "SCHEDULED" ? "cancel" : null;
  const label = action === "end" ? "Kết thúc sớm" : "Hủy chiến dịch";
  async function apply() {
    if (!action || action !== confirm) return;
    setBusy(true);
    setConfirm(false);
    setError("");
    try {
      const result = await saleApi.act(id, action);
      changed(result, true);
      toast.success(action === "end" ? "Đã kết thúc chiến dịch." : "Đã hủy chiến dịch.");
    } catch (e) { setError(e.message); } finally { setBusy(false); }
  }
  return <>
    <AdminPageHeader title={s.name} description={when(s.startsAt) + " – " + when(s.endsAt) + " (giờ Việt Nam)"}
      actions={<><Button to={base} variant="secondary">Danh sách chiến dịch</Button>
        {action && <Button variant="outline" disabled={busy} onClick={() => setConfirm(action)}>{label}</Button>}</>} />
    <div><Phase sale={s} /></div>
    {error && <p role="alert" className={styles.error}>{error}</p>}
    <div className={common.stats}>{Object.entries({
      "Suất đã dùng": s.sold + " / " + s.quota, "Trong đó đang giữ": s.held, "Số đơn": s.orderCount, "Doanh thu": formatVnd(s.revenue),
    }).map(([title, value]) => <div className={common.tile} key={title}><span className={common.tileLabel}>{title}</span>
      <strong className={common.tileValue}>{value}</strong></div>)}</div>
    <section className={styles.card}><h2>Sản phẩm trong chiến dịch</h2>
      <div className={common.tableWrap}><table className={common.table}><thead><tr>
        {["Sản phẩm", "Giá gốc", "Giá sale", "Giới hạn/khách", "Suất đã dùng", "Đang giữ", "Doanh thu"].map(h => <th key={h}>{h}</th>)}</tr></thead>
        <tbody>{data.items.map(i => <tr key={i.productId}><td><strong>{i.name}</strong><small>{i.sku}</small></td>
          <td>{formatVnd(i.originalPrice)}</td><td>{formatVnd(i.salePrice)}</td><td>{i.perCustomerLimit}</td>
          <td>{i.sold} / {i.quota}</td><td>{i.held}</td><td>{formatVnd(i.revenue)}</td></tr>)}</tbody></table></div>
      <p className="body-sm text-secondary">Doanh thu tính theo giá lúc đặt hàng, gồm cả đơn chờ thanh toán. Đơn đã hủy hoặc đã hoàn tiền được loại khỏi thống kê.</p>
    </section>
    <div className={styles.preview} inert={true}><FlashSaleBanner sale={{ ...data, ...s }} /></div>
    <Modal open={!!action && confirm === action} onClose={() => setConfirm(null)} title={label + "?"} footer={<>
      <Button variant="secondary" onClick={() => setConfirm(false)}>Quay lại</Button><Button onClick={apply}>{label}</Button></>}>
      <p>{s.name} · {s.productCount} sản phẩm</p>
      <p>{action === "end" ? "Giá sale sẽ kết thúc ngay tại cửa hàng." : "Chiến dịch sẽ ngừng trước khi bắt đầu."}</p>
    </Modal>
  </>;
}

function Detail({ id }) {
  const { data, isLoading, error } = useSaleDetail(id);
  if (id && isLoading) return <PageLoader />;
  if (error) return <p role="alert">{error.message}</p>;
  return !data || data.campaign.phase === "DRAFT" ? <SaleEditor key={id || "new"} data={data} /> : <PublishedSale data={data} />;
}

export default function AdminFlashSalesPage({ list = false }) {
  const { user } = useAuth();
  const { id } = useParams();
  const { data, isLoading, error } = useSaleAccess(user?.id);
  if (isLoading) return <PageLoader />;
  if (error) return <p role="alert">{error.message}</p>;
  if (!data?.canManage) return <Navigate to="/403" replace />;
  return list ? <List /> : <Detail key={id || "new"} id={id} />;
}
