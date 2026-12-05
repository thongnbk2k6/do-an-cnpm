import { useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import Button from "../../../components/ui/Button/Button";
import Icon from "../../../components/ui/Icon/Icon";
import { Card, EmptyState } from "../../../components/ui/misc/misc";
import { PageLoader } from "../../../components/ui/Spinner/Spinner";
import { AdminPageHeader } from "../../../components/layout/AdminLayout/AdminLayout";
import { formatVnd } from "../../../utils/format";
import { STAGES, formatScore } from "../crmConstants";
import { useCrmOverview, useCrmTopProducts, useRefreshProfiles } from "../hooks/useCrm";
import admin from "../../admin/components/admin.module.css";
import styles from "./crm.module.css";

const RANGES = [7, 30, 90];

/** CRM – Tổng quan: phễu vòng đời khách + sản phẩm được quan tâm nhiều nhất (tracking tổng thể). */
export default function CrmOverviewPage() {
  const navigate = useNavigate();
  const [days, setDays] = useState(30);
  const { data: overview, isLoading, error } = useCrmOverview();
  const { data: top = [], isFetching } = useCrmTopProducts({ days, limit: 10 });
  const refresh = useRefreshProfiles();

  if (isLoading) return <PageLoader />;
  if (error) return <EmptyState icon="lock" title="Không truy cập được CRM" description={error.message} />;

  const counts = overview.stageCounts || {};
  const max = Math.max(1, ...Object.values(counts));

  return (
    <>
      <AdminPageHeader
        title="CRM – Tổng quan"
        description="Vòng đời khách hàng và sản phẩm được quan tâm, tổng hợp từ hành vi xem / thêm giỏ / thêm build."
        actions={
          <>
            <Button variant="secondary" icon="refresh" loading={refresh.isPending} onClick={() => refresh.mutate()}>
              Cập nhật ngay
            </Button>
            <Button variant="secondary" icon="bell" to="/admin/crm/notices">
              Thông báo sản phẩm
            </Button>
            <Button variant="secondary" icon="mail" to="/admin/crm/campaigns">
              Chiến dịch gợi ý
            </Button>
            <Button icon="user" to="/admin/crm/customers">
              Danh sách khách
            </Button>
          </>
        }
      />

      <div className={styles.section}>
        {overview.pendingNotices > 0 && (
          <div className={styles.callout}>
            <Icon name="bell" size={18} />
            <span>
              Có <strong>{overview.pendingNotices}</strong> đề xuất thông báo sản phẩm đang chờ gửi cho người theo dõi.
            </span>
            <Link to="/admin/crm/notices">Xem và gửi</Link>
          </div>
        )}

        {overview.pendingCampaigns > 0 && (
          <div className={styles.callout}>
            <Icon name="mail" size={18} />
            <span>
              Có <strong>{overview.pendingCampaigns}</strong> chiến dịch email gợi ý đang chờ duyệt.
            </span>
            <Link to="/admin/crm/campaigns">Xem và gửi</Link>
          </div>
        )}

        <div className={styles.funnel}>
          {STAGES.map((s) => (
            <button key={s.value} type="button" className={styles.stage} onClick={() => navigate(`/admin/crm/customers?stage=${s.value}`)}>
              <span className="body-sm text-secondary">{s.label}</span>
              <span className={styles.stageCount}>{counts[s.value] ?? 0}</span>
              <span className={styles.stageHint}>{s.hint}</span>
              <span className={styles.stageBar}>
                <span style={{ width: `${((counts[s.value] ?? 0) / max) * 100}%` }} />
              </span>
            </button>
          ))}
        </div>

        {overview.unassignedHotLeads > 0 && (
          <div className={styles.callout}>
            <Icon name="alert" size={18} />
            <span>
              Có <strong>{overview.unassignedHotLeads}</strong> lead nóng chưa có nhân viên phụ trách.
            </span>
            <Link to="/admin/crm/customers?stage=ENGAGED">Xem và phân công</Link>
          </div>
        )}

        <Card>
          <div className={admin.cardHead}>
            <h2 className="h3">Sản phẩm được quan tâm nhiều nhất</h2>
            <div className={styles.rangeTabs}>
              {RANGES.map((d) => (
                <button key={d} type="button" className={d === days ? styles.active : ""} onClick={() => setDays(d)}>
                  {d} ngày
                </button>
              ))}
            </div>
          </div>
          {top.length === 0 ? (
            <EmptyState icon="eye" title="Chưa có dữ liệu" description="Chưa có khách nào xem sản phẩm trong khoảng thời gian này." />
          ) : (
            <div className={admin.tableWrap} style={{ opacity: isFetching ? 0.6 : 1 }}>
              <table className={admin.table}>
                <thead>
                  <tr>
                    <th>#</th>
                    <th>Sản phẩm</th>
                    <th className={admin.right}>Giá</th>
                    <th className={admin.right}>Khách</th>
                    <th className={admin.right}>Lượt xem</th>
                    <th className={admin.right}>Xem kỹ</th>
                    <th className={admin.right}>Thêm giỏ</th>
                    <th className={admin.right}>Thêm build</th>
                    <th className={admin.right}>Điểm</th>
                  </tr>
                </thead>
                <tbody>
                  {top.map((p) => (
                    <tr key={p.productId}>
                      <td className={styles.muted}>{p.rank}</td>
                      <td>
                        <div className={admin.productCell}>
                          {p.imageUrl ? <img src={p.imageUrl} alt="" className={styles.thumb} /> : <span className={styles.thumb} />}
                          <div>
                            <Link to={`/products/${p.productId}`} target="_blank">
                              {p.name}
                            </Link>
                            <div className="caption text-tertiary">
                              {p.brand} · tồn {p.stock}
                            </div>
                          </div>
                        </div>
                      </td>
                      <td className={`${admin.right} ${styles.nowrap}`}>{formatVnd(p.price)}</td>
                      <td className={admin.right}>{p.visitors}</td>
                      <td className={admin.right}>{p.views}</td>
                      <td className={admin.right}>{p.engaged}</td>
                      <td className={admin.right}>{p.addToCart}</td>
                      <td className={admin.right}>{p.addToBuild}</td>
                      <td className={`${admin.right} ${styles.score}`}>{formatScore(p.score)}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
          <p className="caption text-tertiary" style={{ marginTop: 8 }}>
            Điểm = Xem ×1 + Xem kỹ (≥ 45 giây) ×3 + Thêm giỏ ×5 + Thêm build ×5 + Theo dõi ×10. "Khách" = số trình duyệt khác nhau.
          </p>
        </Card>
      </div>
    </>
  );
}
