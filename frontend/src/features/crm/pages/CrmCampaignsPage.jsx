import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import Badge from "../../../components/ui/Badge/Badge";
import Button from "../../../components/ui/Button/Button";
import Modal from "../../../components/ui/Modal/Modal";
import { EmptyState, Tabs } from "../../../components/ui/misc/misc";
import { PageLoader } from "../../../components/ui/Spinner/Spinner";
import { AdminPageHeader } from "../../../components/layout/AdminLayout/AdminLayout";
import { formatDateTime, formatVnd } from "../../../utils/format";
import { CAMPAIGN_TRIGGER, EMAIL_STATUS, SUPPRESS_REASON } from "../crmConstants";
import {
  useCampaign,
  useCampaignPreview,
  useCampaigns,
  useDismissCampaign,
  useGenerateCampaigns,
  useSendCampaign,
} from "../hooks/useCrm";
import { useToast } from "../../../components/ui/Toast/ToastContext";
import admin from "../../admin/components/admin.module.css";
import styles from "./crm.module.css";

const TABS = [
  { value: "PENDING_APPROVAL", label: "Chờ gửi" },
  { value: "SENT", label: "Đã gửi" },
  { value: "DISMISSED", label: "Đã bỏ qua" },
  { value: "", label: "Tất cả" },
];
const STATUS = {
  PENDING_APPROVAL: { label: "Chờ gửi", badge: "warning" },
  SENT: { label: "Đã gửi", badge: "success" },
  DISMISSED: { label: "Đã bỏ qua", badge: "neutral" },
};

/** Ai quyết định, lúc nào, gửi bao nhiêu người (log hiện ngay trên danh sách). */
function Decision({ c }) {
  if (c.status === "SENT")
    return (
      <span className={styles.decision}>
        {c.decidedByName} gửi {c.sentCount} người · {formatDateTime(c.decidedAt)}
      </span>
    );
  if (c.status === "DISMISSED")
    return (
      <span className={styles.decision}>
        {c.decidedByName ? `${c.decidedByName} bỏ qua` : "Hệ thống tự bỏ qua"} · {formatDateTime(c.decidedAt)}
        {c.decisionNote && <div className="caption text-tertiary">{c.decisionNote}</div>}
      </span>
    );
  return null;
}

/** Bảng khách trong chiến dịch: sản phẩm gợi ý + được gửi / bị chặn vì sao. */
function Recipients({ rows }) {
  if (!rows.length) return <EmptyState icon="user" title="Không có khách nào" />;
  return (
    <div className={admin.tableWrap}>
      <table className={admin.table}>
        <thead>
          <tr>
            <th>Khách</th>
            <th>Sản phẩm gợi ý</th>
            <th>Trạng thái</th>
          </tr>
        </thead>
        <tbody>
          {rows.map((r) => (
            <tr key={r.customerId}>
              <td>
                <Link to={`/admin/crm/customers/${r.customerId}`}>{r.fullName}</Link>
                <div className="caption text-tertiary">{r.email}</div>
              </td>
              <td>
                <ul className={styles.productList}>
                  {r.products.map((p) => (
                    <li key={p.id}>
                      {p.name} <span className="text-tertiary">· {formatVnd(p.price)}</span>
                    </li>
                  ))}
                </ul>
              </td>
              <td>
                {r.status === "SUPPRESSED" ? (
                  <>
                    <Badge status="neutral" icon={false}>
                      Bị chặn
                    </Badge>
                    <div className="caption text-tertiary">{SUPPRESS_REASON[r.suppressReason] || r.suppressReason}</div>
                  </>
                ) : r.status === "SENT" ? (
                  <Badge status={EMAIL_STATUS[r.emailStatus]?.badge || "success"} icon={false}>
                    {EMAIL_STATUS[r.emailStatus]?.label || "Đã gửi"}
                  </Badge>
                ) : (
                  <Badge status="info" icon={false}>
                    Sẽ nhận email
                  </Badge>
                )}
              </td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}

/** Hộp chiến dịch: danh sách khách + xem trước email + lời nhắn → bấm gửi cho tất cả khách đủ điều kiện. */
function CampaignDialog({ campaignId, onClose }) {
  const [view, setView] = useState("recipients");
  const [message, setMessage] = useState("");
  const [previewMessage, setPreviewMessage] = useState("");
  const { data, isLoading } = useCampaign(campaignId);
  const send = useSendCampaign();
  const dismiss = useDismissCampaign();
  const toast = useToast();
  useEffect(() => {
    const t = setTimeout(() => setPreviewMessage(message), 500);
    return () => clearTimeout(t);
  }, [message]);
  const pending = data?.campaign.status === "PENDING_APPROVAL";
  const { data: html, isFetching } = useCampaignPreview(view === "preview" ? campaignId : null, previewMessage);

  const c = data?.campaign;
  const eligible = data ? data.recipients.filter((r) => r.status === "ELIGIBLE").length : 0;
  const onSend = () =>
    send.mutate(
      { id: campaignId, message },
      {
        onSuccess: (res) => {
          if (res.status === "SENT") toast.success(`Đã xếp ${res.sentCount} email vào hàng đợi gửi`);
          else toast.error(res.decisionNote || "Không còn khách đủ điều kiện");
          onClose();
        },
      }
    );

  return (
    <Modal
      open
      width={760}
      onClose={onClose}
      icon={CAMPAIGN_TRIGGER[c?.trigger]?.icon || "mail"}
      title={c ? CAMPAIGN_TRIGGER[c.trigger]?.label : "Chiến dịch"}
      footer={
        pending ? (
          <>
            <Button
              variant="secondary"
              loading={dismiss.isPending}
              onClick={() => dismiss.mutate({ id: campaignId, message: message || undefined }, { onSuccess: onClose })}
            >
              Bỏ qua chiến dịch
            </Button>
            <Button icon="send" loading={send.isPending} disabled={eligible === 0} onClick={onSend}>
              Gửi cho tất cả {eligible} khách
            </Button>
          </>
        ) : (
          <Button variant="secondary" onClick={onClose}>
            Đóng
          </Button>
        )
      }
    >
      {isLoading || !c ? (
        <PageLoader />
      ) : (
        <div className={admin.stack}>
          <p className="body-sm">{c.summary}</p>
          {pending && (
            <label className="body-sm">
              Lời nhắn thêm vào email (không bắt buộc)
              <textarea
                className={styles.textarea}
                maxLength={1000}
                value={message}
                onChange={(e) => setMessage(e.target.value)}
                placeholder="Ví dụ: Nhập mã SMARTPC giảm thêm 3% đến hết Chủ nhật."
              />
            </label>
          )}
          {!pending && c.message && (
            <p className="body-sm">
              <span className="text-secondary">Lời nhắn đã gửi: </span>
              {c.message}
            </p>
          )}
          <Tabs
            value={view}
            onChange={setView}
            items={[
              { value: "recipients", label: "Khách hàng", count: data.recipients.length },
              { value: "preview", label: "Xem trước email" },
            ]}
          />
          {view === "recipients" ? (
            <Recipients rows={data.recipients} />
          ) : (
            <div>
              <span className="body-sm text-secondary">
                Email mẫu của khách đầu tiên{isFetching ? " (đang cập nhật…)" : ""}
              </span>
              <iframe title="Xem trước email" className={styles.previewFrame} srcDoc={html || ""} sandbox="" />
            </div>
          )}
          {pending && (
            <p className="caption text-tertiary">
              Lúc bấm gửi, hệ thống kiểm tra lại từng khách (opt-in, đã mua, giới hạn tần suất) rồi xếp email cho tất cả khách
              còn đủ điều kiện. Mỗi email có link hủy đăng ký 1 chạm. Hệ thống ghi lại người gửi, thời điểm và số người nhận.
            </p>
          )}
        </div>
      )}
    </Modal>
  );
}

/** CRM – Chiến dịch gợi ý: hệ thống gom khách theo trigger, nhân viên xem rồi quyết định gửi hay bỏ qua. */
export default function CrmCampaignsPage() {
  const [tab, setTab] = useState("PENDING_APPROVAL");
  const [openId, setOpenId] = useState(null);
  const { data: campaigns = [], isLoading, isFetching, error } = useCampaigns(tab || undefined);
  const generate = useGenerateCampaigns();

  if (isLoading) return <PageLoader />;
  if (error) return <EmptyState icon="lock" title="Không truy cập được CRM" description={error.message} />;

  return (
    <>
      <AdminPageHeader
        title="CRM – Chiến dịch email gợi ý"
        description="Mỗi sáng 9h hệ thống quét giỏ hàng bỏ quên và lead nóng; khi sản phẩm khách quan tâm giảm giá ≥ 5% thì tạo chiến dịch ngay. Chỉ khách đã đồng ý mới nhận email."
        breadcrumb={
          <Link to="/admin/crm" className="caption text-secondary">
            ← CRM tổng quan
          </Link>
        }
        actions={
          <Button variant="secondary" icon="refresh" loading={generate.isPending} onClick={() => generate.mutate()}>
            Quét ngay
          </Button>
        }
      />
      <Tabs value={tab} onChange={setTab} items={TABS} />

      {campaigns.length === 0 ? (
        <EmptyState
          icon="mail"
          title={tab === "PENDING_APPROVAL" ? "Không có chiến dịch nào đang chờ" : "Chưa có chiến dịch"}
          description="Chiến dịch chỉ được tạo khi có ít nhất một khách đủ điều kiện. Bấm “Quét ngay” để kiểm tra lại."
        />
      ) : (
        <div className={admin.tableWrap} style={{ opacity: isFetching ? 0.6 : 1 }}>
          <table className={admin.table}>
            <thead>
              <tr>
                <th>Loại</th>
                <th>Nội dung</th>
                <th className={admin.right}>Đủ điều kiện</th>
                <th className={admin.right}>Bị chặn</th>
                <th>Trạng thái</th>
                <th>Cập nhật</th>
                <th />
              </tr>
            </thead>
            <tbody>
              {campaigns.map((c) => (
                <tr key={c.id}>
                  <td>
                    <Badge status={CAMPAIGN_TRIGGER[c.trigger]?.badge} icon={false}>
                      {CAMPAIGN_TRIGGER[c.trigger]?.label || c.trigger}
                    </Badge>
                  </td>
                  <td>
                    {c.productId ? (
                      <div className={admin.productCell}>
                        {c.productImageUrl ? <img src={c.productImageUrl} alt="" className={styles.thumb} /> : <span className={styles.thumb} />}
                        <div className={styles.change}>
                          <Link to={`/products/${c.productId}`} target="_blank">
                            {c.productName}
                          </Link>
                          <span>
                            <span className={styles.strike}>{formatVnd(c.oldPrice)}</span> → <strong>{formatVnd(c.newPrice)}</strong>
                          </span>
                        </div>
                      </div>
                    ) : (
                      <span className="body-sm">{c.summary}</span>
                    )}
                  </td>
                  <td className={admin.right}>{c.status === "SENT" ? c.sentCount : c.eligibleCount}</td>
                  <td className={admin.right}>{c.suppressedCount}</td>
                  <td>
                    <Badge status={STATUS[c.status]?.badge} icon={false}>
                      {STATUS[c.status]?.label}
                    </Badge>
                    <div>
                      <Decision c={c} />
                    </div>
                  </td>
                  <td className={styles.nowrap}>{formatDateTime(c.updatedAt)}</td>
                  <td>
                    <Button size="sm" variant={c.status === "PENDING_APPROVAL" ? "primary" : "secondary"} onClick={() => setOpenId(c.id)}>
                      {c.status === "PENDING_APPROVAL" ? "Xem & gửi" : "Chi tiết"}
                    </Button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
      {openId && <CampaignDialog campaignId={openId} onClose={() => setOpenId(null)} />}
    </>
  );
}
