import { Link, useParams } from "react-router-dom";
import Badge from "../../../components/ui/Badge/Badge";
import Icon from "../../../components/ui/Icon/Icon";
import { Card, EmptyState } from "../../../components/ui/misc/misc";
import { PageLoader } from "../../../components/ui/Spinner/Spinner";
import { AdminPageHeader } from "../../../components/layout/AdminLayout/AdminLayout";
import { formatDate, formatDateTime, formatVnd } from "../../../utils/format";
import { EMAIL_STATUS, EVENT_ICON, EVENT_LABEL, STAGE_BY_VALUE, formatScore } from "../crmConstants";
import { useAssignStaff, useCrmCustomer, useCrmStaff, useCustomerEmails } from "../hooks/useCrm";
import admin from "../../admin/components/admin.module.css";
import styles from "./crm.module.css";

const STRONG_EVENTS = ["ADD_TO_CART", "ADD_TO_BUILD", "WATCH"];
const EMAIL_KIND = { RECOMMENDATION: "Gợi ý", PRODUCT_NOTICE: "Thông báo theo dõi" };

/** Email gợi ý (GĐ5) + thông báo sản phẩm theo dõi (GĐ4) khách đã nhận. */
function ReceivedEmails({ customerId }) {
  const { data: emails = [], isLoading } = useCustomerEmails(customerId);
  return (
    <Card>
      <div className={admin.cardHead}>
        <h2 className="h3">Email marketing đã nhận</h2>
        <span className="caption text-tertiary">Gợi ý: tối đa 1 email / 48 giờ, 2 email / tuần</span>
      </div>
      {isLoading ? null : emails.length === 0 ? (
        <p className="body-sm text-tertiary">Khách chưa nhận email gợi ý hay thông báo nào.</p>
      ) : (
        <ul className={styles.timeline}>
          {emails.map((e) => (
            <li key={e.id} className={styles.event}>
              <span className={styles.eventIcon}>
                <Icon name={e.kind === "PRODUCT_NOTICE" ? "bell" : "mail"} size={16} />
              </span>
              <span>
                <span className="caption text-tertiary">{EMAIL_KIND[e.kind] || e.kind} · </span>
                {e.subject}{" "}
                <Badge status={EMAIL_STATUS[e.status]?.badge} icon={false}>
                  {EMAIL_STATUS[e.status]?.label || e.status}
                </Badge>
              </span>
              <span className={`caption text-tertiary ${styles.nowrap}`}>{formatDateTime(e.sentAt || e.createdAt)}</span>
            </li>
          ))}
        </ul>
      )}
    </Card>
  );
}

/** CRM – Hồ sơ 360° của một khách: thông tin, giai đoạn, phân công, bảng xếp hạng sở thích, dòng thời gian hành vi. */
export default function CrmCustomerDetailPage() {
  const { customerId } = useParams();
  const { data: c, isLoading, error } = useCrmCustomer(customerId);
  const { data: staff = [] } = useCrmStaff();
  const assign = useAssignStaff();

  if (isLoading) return <PageLoader />;
  if (error) return <EmptyState icon="user" title="Không mở được hồ sơ" description={error.message} />;

  const stage = STAGE_BY_VALUE[c.stage];
  const topScore = Math.max(1, ...c.interests.map((i) => Number(i.score)));

  return (
    <>
      <AdminPageHeader
        title={c.fullName}
        description={c.email}
        breadcrumb={
          <Link to="/admin/crm/customers" className="caption text-secondary">
            ← Danh sách khách
          </Link>
        }
      />
      <div className={admin.detail} style={{ gridTemplateColumns: "340px 1fr" }}>
        {/* Cột trái: hồ sơ + phân công */}
        <Card className={styles.profile}>
          <div className={styles.profileHead}>
            <span className={styles.avatar}>{(c.fullName || "?").charAt(0).toUpperCase()}</span>
            <div>
              <Badge status={stage?.badge} icon={false}>
                {stage?.label || c.stage}
              </Badge>
              <div className="caption text-tertiary" style={{ marginTop: 4 }}>
                {stage?.hint} · từ {formatDate(c.stageChangedAt)}
              </div>
            </div>
          </div>
          <dl className={styles.facts}>
            <dt>Điện thoại</dt>
            <dd>{c.phone || "—"}</dd>
            <dt>Đơn đã mua</dt>
            <dd>{c.orderCount}</dd>
            <dt>Mua gần nhất</dt>
            <dd>{formatDateTime(c.lastOrderAt)}</dd>
            <dt>Hoạt động gần nhất</dt>
            <dd>{formatDateTime(c.lastActivityAt)}</dd>
            <dt>Tổng điểm quan tâm</dt>
            <dd className={styles.score}>{formatScore(c.totalScore)}</dd>
            <dt>Nhận email marketing</dt>
            <dd>{c.marketingOptIn ? <Badge status="success">Đã đồng ý</Badge> : <span className={styles.muted}>Chưa đồng ý</span>}</dd>
          </dl>
          <div className={styles.assign}>
            <label htmlFor="assignee" className="body-sm text-secondary">
              Nhân viên phụ trách
            </label>
            <select
              id="assignee"
              value={c.assignedStaff?.id || ""}
              disabled={assign.isPending}
              onChange={(e) => assign.mutate({ customerId: c.customerId, staffId: e.target.value || null })}
            >
              <option value="">— Chưa phân công —</option>
              {staff.map((s) => (
                <option key={s.id} value={s.id}>
                  {s.fullName} ({s.role === "OWNER" ? "Chủ cửa hàng" : "Nhân viên"})
                </option>
              ))}
            </select>
          </div>
        </Card>

        {/* Cột phải: sở thích + hành vi */}
        <div className={admin.stack}>
          <Card>
            <div className={admin.cardHead}>
              <h2 className="h3">Sản phẩm quan tâm</h2>
              <span className="caption text-tertiary">Điểm giảm 10% mỗi ngày nếu không tương tác lại</span>
            </div>
            {c.interests.length === 0 ? (
              <EmptyState icon="eye" title="Chưa có dữ liệu quan tâm" description="Khách chưa xem sản phẩm nào khi đã đăng nhập hoặc chưa đồng ý tracking." />
            ) : (
              <ol className={styles.interests}>
                {c.interests.map((i, idx) => (
                  <li key={i.productId} className={styles.interest}>
                    <span className={styles.rank}>{idx + 1}</span>
                    {i.imageUrl ? <img src={i.imageUrl} alt="" className={styles.thumb} /> : <span className={styles.thumb} />}
                    <div className={styles.interestBody}>
                      <Link to={`/products/${i.productId}`} target="_blank">
                        {i.name}
                      </Link>
                      <div className={styles.track}>
                        <div className={styles.fill} style={{ width: `${(Number(i.score) / topScore) * 100}%` }} />
                      </div>
                      <span className="caption text-tertiary">
                        {formatVnd(i.price)} · tương tác {formatDateTime(i.lastEventAt)}
                      </span>
                    </div>
                    <span className={styles.score}>{formatScore(i.score)}</span>
                  </li>
                ))}
              </ol>
            )}
          </Card>

          <Card>
            <div className={admin.cardHead}>
              <h2 className="h3">Hành vi gần đây</h2>
            </div>
            {c.recentActivity.length === 0 ? (
              <p className="body-sm text-tertiary">Chưa có hành vi nào được ghi nhận.</p>
            ) : (
              <ul className={styles.timeline}>
                {c.recentActivity.map((e, idx) => (
                  <li key={`${e.occurredAt}-${idx}`} className={`${styles.event} ${STRONG_EVENTS.includes(e.type) ? styles.eventStrong : ""}`}>
                    <span className={styles.eventIcon}>
                      <Icon name={EVENT_ICON[e.type] || "circle"} size={16} />
                    </span>
                    <span>
                      <strong>{EVENT_LABEL[e.type] || e.type}</strong> · {e.productName || "Sản phẩm đã xoá"}
                      {e.dwellSeconds ? <span className={styles.muted}> ({e.dwellSeconds} giây)</span> : null}
                    </span>
                    <span className={`caption text-tertiary ${styles.nowrap}`}>{formatDateTime(e.occurredAt)}</span>
                  </li>
                ))}
              </ul>
            )}
          </Card>

          <ReceivedEmails customerId={c.customerId} />
        </div>
      </div>
    </>
  );
}
