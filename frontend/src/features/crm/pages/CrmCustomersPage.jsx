import { useEffect, useState } from "react";
import { Link, useNavigate, useSearchParams } from "react-router-dom";
import Badge from "../../../components/ui/Badge/Badge";
import Icon from "../../../components/ui/Icon/Icon";
import { EmptyState, Pagination, Tabs } from "../../../components/ui/misc/misc";
import { PageLoader } from "../../../components/ui/Spinner/Spinner";
import { AdminPageHeader } from "../../../components/layout/AdminLayout/AdminLayout";
import { formatDateTime } from "../../../utils/format";
import { STAGES, STAGE_BY_VALUE, formatScore } from "../crmConstants";
import { useCrmCustomers, useCrmOverview } from "../hooks/useCrm";
import admin from "../../admin/components/admin.module.css";
import styles from "./crm.module.css";

const PAGE_SIZE = 20;

/** CRM – Danh sách khách: lọc theo giai đoạn, theo người phụ trách, tìm tên / email. Bộ lọc nằm trên URL. */
export default function CrmCustomersPage() {
  const navigate = useNavigate();
  const [params, setParams] = useSearchParams();
  const stage = params.get("stage") || "";
  const assignee = params.get("assignee") || "";
  const page = Number(params.get("page") || 1);
  const [keyword, setKeyword] = useState(params.get("q") || "");

  // Tìm kiếm chờ người dùng dừng gõ 300ms rồi mới gọi API.
  useEffect(() => {
    if (keyword === (params.get("q") || "")) return undefined;   // không đổi thì không reset trang
    const t = setTimeout(() => update({ q: keyword }), 300);
    return () => clearTimeout(t);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [keyword]);

  function update(changes) {
    const next = new URLSearchParams(params);
    Object.entries(changes).forEach(([k, v]) => (v ? next.set(k, v) : next.delete(k)));
    if (!("page" in changes)) next.delete("page");
    if (next.toString() !== params.toString()) setParams(next, { replace: true });
  }

  const { data: overview } = useCrmOverview();
  const { data, isLoading, isFetching, error } = useCrmCustomers({
    stage: stage || undefined,
    assignee: assignee || undefined,
    q: params.get("q") || undefined,
    page: page - 1,
    size: PAGE_SIZE,
  });

  if (isLoading) return <PageLoader />;
  if (error) return <EmptyState icon="lock" title="Không truy cập được CRM" description={error.message} />;

  const counts = overview?.stageCounts || {};
  const tabs = [
    { value: "", label: "Tất cả", count: overview?.totalCustomers },
    ...STAGES.map((s) => ({ value: s.value, label: s.label, count: counts[s.value] })),
  ];

  return (
    <>
      <AdminPageHeader
        title="CRM – Khách hàng"
        description="Giai đoạn được tính tự động từ đơn hàng và điểm quan tâm; mở hồ sơ để xem sở thích và phân công nhân viên."
        breadcrumb={
          <Link to="/admin/crm" className="caption text-secondary">
            ← CRM tổng quan
          </Link>
        }
      />
      <Tabs value={stage} onChange={(v) => update({ stage: v })} items={tabs} />
      <div className={admin.toolbar}>
        <div className={admin.search}>
          <Icon name="search" size={16} />
          <input value={keyword} onChange={(e) => setKeyword(e.target.value)} placeholder="Tên hoặc email khách..." />
        </div>
        <select className={admin.select} value={assignee} onChange={(e) => update({ assignee: e.target.value })} aria-label="Người phụ trách">
          <option value="">Mọi người phụ trách</option>
          <option value="me">Khách tôi phụ trách</option>
        </select>
      </div>

      {data.content.length === 0 ? (
        <EmptyState icon="user" title="Không có khách phù hợp" description="Thử bỏ bớt bộ lọc hoặc bấm “Cập nhật ngay” ở trang tổng quan." />
      ) : (
        <div className={admin.tableWrap} style={{ opacity: isFetching ? 0.6 : 1 }}>
          <table className={admin.table}>
            <thead>
              <tr>
                <th>Khách</th>
                <th>Giai đoạn</th>
                <th className={admin.right}>Điểm quan tâm</th>
                <th>Quan tâm nhất</th>
                <th className={admin.right}>Đơn đã mua</th>
                <th>Hoạt động gần nhất</th>
                <th>Phụ trách</th>
              </tr>
            </thead>
            <tbody>
              {data.content.map((c) => {
                const s = STAGE_BY_VALUE[c.stage];
                return (
                  <tr key={c.customerId} className={admin.clickable} onClick={() => navigate(`/admin/crm/customers/${c.customerId}`)}>
                    <td>
                      <strong>{c.fullName}</strong>
                      <div className="caption text-tertiary">{c.email}</div>
                    </td>
                    <td>
                      <Badge status={s?.badge} icon={false}>
                        {s?.label || c.stage}
                      </Badge>
                    </td>
                    <td className={`${admin.right} ${styles.score}`}>{formatScore(c.totalScore)}</td>
                    <td>{c.topProduct?.name || <span className={styles.muted}>—</span>}</td>
                    <td className={admin.right}>{c.orderCount}</td>
                    <td className={styles.nowrap}>{formatDateTime(c.lastActivityAt)}</td>
                    <td>{c.assignedStaff?.fullName || <span className={styles.muted}>Chưa phân công</span>}</td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        </div>
      )}
      <div className={admin.footer}>
        <span>{data.totalElements} khách</span>
        <Pagination page={page} totalPages={data.totalPages} onChange={(p) => update({ page: String(p) })} />
      </div>
    </>
  );
}
