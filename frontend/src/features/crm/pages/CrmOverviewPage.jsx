import { useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import Badge from "../../../components/ui/Badge/Badge";
import Button from "../../../components/ui/Button/Button";
import Icon from "../../../components/ui/Icon/Icon";
import { Card, EmptyState } from "../../../components/ui/misc/misc";
import { PageLoader } from "../../../components/ui/Spinner/Spinner";
import { AdminPageHeader } from "../../../components/layout/AdminLayout/AdminLayout";
import { formatVnd } from "../../../utils/format";
import { EMAIL_STATUS, STAGES, SUPPRESS_REASON, formatScore } from "../crmConstants";
import { useCrmDashboard, useCrmOverview, useCrmTopProducts, useRefreshProfiles } from "../hooks/useCrm";
import LineChart from "../components/charts/LineChart";
import HBarList from "../components/charts/HBarList";
import admin from "../../admin/components/admin.module.css";
import styles from "./crm.module.css";

const RANGES = [7, 30, 90];
const TRACK_SERIES = [
  { key: "views", label: "Lượt xem" },
  { key: "engaged", label: "Xem kỹ" },
  { key: "addToCart", label: "Thêm giỏ" },
  { key: "addToBuild", label: "Thêm build" },
];
const EMAIL_KIND = { RECOMMENDATION: "Email gợi ý", PRODUCT_NOTICE: "Thông báo theo dõi" };
const percent = (part, whole) => (whole ? `${Math.round((part / whole) * 100)}%` : "–");
const shortDay = (iso) => {
  const [, m, d] = iso.split("-");
  return `${d}/${m}`;
};

/** ① Ô chỉ số chính. */
function Kpis({ k, days }) {
  const tiles = [
    { label: "Khách hàng", value: k.totalCustomers, note: "có hồ sơ CRM" },
    { label: "Đồng ý nhận email gợi ý", value: k.optedIn, note: `${Math.round(k.optInRate * 100)}% khách hàng` },
    { label: "Khách đang theo dõi sản phẩm", value: k.activeWatchers, note: `${k.activeWatches} lượt theo dõi` },
    { label: "Email marketing đã gửi", value: k.emailsSent, note: `${days} ngày qua` },
  ];
  return (
    <div className={admin.stats}>
      {tiles.map((t) => (
        <div key={t.label} className={admin.tile}>
          <span className={admin.tileLabel}>{t.label}</span>
          <span className={admin.tileValue}>{t.value.toLocaleString("vi-VN")}</span>
          <span className="caption text-tertiary">{t.note}</span>
        </div>
      ))}
    </div>
  );
}

/** ③ Email theo loại và trạng thái (bảng: chỉ 2 dòng × 4 trạng thái, biểu đồ không cần thiết). */
function EmailTable({ rows }) {
  const cols = ["SENT", "PENDING", "FAILED", "SUPPRESSED"];
  const key = { SENT: "sent", PENDING: "pending", FAILED: "failed", SUPPRESSED: "suppressed" };
  return (
    <div className={admin.tableWrap}>
      <table className={admin.table}>
        <thead>
          <tr>
            <th>Loại</th>
            {cols.map((c) => (
              <th key={c} className={admin.right}>
                <Badge status={EMAIL_STATUS[c].badge} icon={false}>
                  {EMAIL_STATUS[c].label}
                </Badge>
              </th>
            ))}
          </tr>
        </thead>
        <tbody>
          {rows.map((r) => (
            <tr key={r.kind}>
              <td>{EMAIL_KIND[r.kind] || r.kind}</td>
              {cols.map((c) => (
                <td key={c} className={admin.right}>
                  {r[key[c]]}
                </td>
              ))}
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}

/** ⑤ Phễu chuyển đổi của một loại email: gửi → quay lại xem → thêm giỏ → đặt hàng. */
function ConversionFunnel({ c }) {
  const steps = [
    { key: "emails", label: "Đã gửi", value: c.emails },
    { key: "visited", label: "Quay lại xem", value: c.visited },
    { key: "addedToCart", label: "Thêm vào giỏ", value: c.addedToCart },
    { key: "ordered", label: "Đặt hàng", value: c.ordered },
  ];
  return (
    <div>
      <h3 className="body-sm" style={{ margin: "0 0 8px", fontWeight: 600 }}>
        {EMAIL_KIND[c.kind] || c.kind}
      </h3>
      {c.emails === 0 ? (
        <p className="body-sm text-tertiary">Chưa gửi email nào trong kỳ.</p>
      ) : (
        <HBarList
          ariaLabel={`Phễu chuyển đổi ${EMAIL_KIND[c.kind]}`}
          max={c.emails}
          items={steps.map((s, i) => ({ ...s, note: i === 0 ? undefined : percent(s.value, c.emails) }))}
        />
      )}
    </div>
  );
}

/** CRM – Tổng quan / dashboard: một bộ lọc thời gian cho toàn trang. */
export default function CrmOverviewPage() {
  const navigate = useNavigate();
  const [days, setDays] = useState(30);
  const { data: overview, isLoading, error } = useCrmOverview();
  const { data: dash, isFetching: dashFetching } = useCrmDashboard(days);
  const { data: top = [], isFetching } = useCrmTopProducts({ days, limit: 10 });
  const refresh = useRefreshProfiles();

  if (isLoading) return <PageLoader />;
  if (error) return <EmptyState icon="lock" title="Không truy cập được CRM" description={error.message} />;

  const counts = overview.stageCounts || {};
  const max = Math.max(1, ...Object.values(counts));
  const suppressionTotal = dash ? dash.suppression.reduce((s, r) => s + r.total, 0) : 0;

  return (
    <>
      <AdminPageHeader
        title="CRM – Tổng quan"
        description="Vòng đời khách hàng, hành vi xem sản phẩm và hiệu quả email marketing."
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
        {overview.unassignedHotLeads > 0 && (
          <div className={styles.callout}>
            <Icon name="alert" size={18} />
            <span>
              Có <strong>{overview.unassignedHotLeads}</strong> lead nóng chưa có nhân viên phụ trách.
            </span>
            <Link to="/admin/crm/customers?stage=ENGAGED">Xem và phân công</Link>
          </div>
        )}

        {/* Bộ lọc thời gian chung cho mọi khối bên dưới (trừ phễu vòng đời: trạng thái hiện tại) */}
        <div className={styles.filterRow}>
          <span className="body-sm text-secondary">Khoảng thời gian</span>
          <div className={styles.rangeTabs}>
            {RANGES.map((d) => (
              <button key={d} type="button" className={d === days ? styles.active : ""} onClick={() => setDays(d)}>
                {d} ngày
              </button>
            ))}
          </div>
        </div>

        {dash && <Kpis k={dash.kpis} days={days} />}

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

        {dash && (
          <div className={styles.section} style={{ opacity: dashFetching ? 0.6 : 1 }}>
            {/* ② Tracking theo ngày */}
            <Card>
              <div className={admin.cardHead}>
                <h2 className="h3">Hành vi khách theo ngày</h2>
                <span className="caption text-tertiary">Chỉ tính trình duyệt đã đồng ý cookie</span>
              </div>
              <LineChart
                data={dash.daily}
                series={TRACK_SERIES}
                formatX={shortDay}
                extraColumns={[{ key: "watches", label: "Theo dõi" }]}
              />
            </Card>

            <div className={admin.row2eq}>
              {/* ③ Hiệu quả email */}
              <Card>
                <div className={admin.cardHead}>
                  <h2 className="h3">Email marketing</h2>
                  <span className="caption text-tertiary">Email tạo trong {days} ngày</span>
                </div>
                <EmailTable rows={dash.emails} />
              </Card>

              {/* ④ Vì sao khách bị chặn */}
              <Card>
                <div className={admin.cardHead}>
                  <h2 className="h3">Vì sao khách không nhận email gợi ý</h2>
                  <span className="caption text-tertiary">{suppressionTotal} lượt bị chặn</span>
                </div>
                {dash.suppression.length === 0 ? (
                  <p className="body-sm text-tertiary">Chưa có khách nào bị bộ lọc chặn trong kỳ.</p>
                ) : (
                  <HBarList
                    ariaLabel="Số lượt bị chặn theo lý do"
                    items={dash.suppression.map((r) => ({
                      key: r.reason,
                      label: SUPPRESS_REASON[r.reason] || r.reason,
                      value: r.total,
                      note: percent(r.total, suppressionTotal),
                    }))}
                  />
                )}
              </Card>
            </div>

            {/* ⑤ Chuyển đổi sau email */}
            <Card>
              <div className={admin.cardHead}>
                <h2 className="h3">Chuyển đổi sau email</h2>
                <span className="caption text-tertiary">
                  Trong {dash.conversionWindowDays} ngày sau khi nhận email, khách có quay lại không (bất kỳ sản phẩm nào)
                </span>
              </div>
              <div className={admin.row2eq}>
                {dash.conversion.map((c) => (
                  <ConversionFunnel key={c.kind} c={c} />
                ))}
              </div>
            </Card>
          </div>
        )}

        <Card>
          <div className={admin.cardHead}>
            <h2 className="h3">Sản phẩm được quan tâm nhiều nhất</h2>
            <span className="caption text-tertiary">{days} ngày qua</span>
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

        {/* ⑥ Sản phẩm được theo dõi nhiều (trạng thái hiện tại) */}
        {dash && (
          <Card>
            <div className={admin.cardHead}>
              <h2 className="h3">Sản phẩm được theo dõi nhiều nhất</h2>
              <span className="caption text-tertiary">Hiện tại · gợi ý nên giảm giá hoặc nhập thêm</span>
            </div>
            {dash.topWatched.length === 0 ? (
              <EmptyState icon="bell" title="Chưa có ai theo dõi sản phẩm" />
            ) : (
              <div className={admin.tableWrap}>
                <table className={admin.table}>
                  <thead>
                    <tr>
                      <th>Sản phẩm</th>
                      <th className={admin.right}>Người theo dõi</th>
                      <th className={admin.right}>Giá hiện tại</th>
                      <th className={admin.right}>Giá cao nhất lúc theo dõi</th>
                      <th className={admin.right}>Tồn kho</th>
                    </tr>
                  </thead>
                  <tbody>
                    {dash.topWatched.map((p) => (
                      <tr key={p.productId}>
                        <td>
                          <div className={admin.productCell}>
                            {p.imageUrl ? <img src={p.imageUrl} alt="" className={styles.thumb} /> : <span className={styles.thumb} />}
                            <Link to={`/products/${p.productId}`} target="_blank">
                              {p.name}
                            </Link>
                          </div>
                        </td>
                        <td className={`${admin.right} ${styles.score}`}>{p.watchers}</td>
                        <td className={`${admin.right} ${styles.nowrap}`}>{formatVnd(p.price)}</td>
                        <td className={`${admin.right} ${styles.nowrap}`}>{formatVnd(p.maxWatchedPrice)}</td>
                        <td className={admin.right}>
                          {p.stock > 0 ? (
                            p.stock
                          ) : (
                            <Badge status="error" icon={false}>
                              Hết hàng
                            </Badge>
                          )}
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </Card>
        )}
      </div>
    </>
  );
}
