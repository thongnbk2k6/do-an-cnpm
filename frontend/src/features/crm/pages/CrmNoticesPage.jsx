import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import Badge from "../../../components/ui/Badge/Badge";
import Button from "../../../components/ui/Button/Button";
import Modal from "../../../components/ui/Modal/Modal";
import { EmptyState, Tabs } from "../../../components/ui/misc/misc";
import { PageLoader } from "../../../components/ui/Spinner/Spinner";
import { AdminPageHeader } from "../../../components/layout/AdminLayout/AdminLayout";
import { formatDateTime, formatVnd } from "../../../utils/format";
import { useDismissNotice, useNoticePreview, useNotices, useSendNotice } from "../hooks/useCrm";
import admin from "../../admin/components/admin.module.css";
import styles from "./crm.module.css";

const TABS = [
  { value: "PENDING_APPROVAL", label: "Chờ gửi" },
  { value: "SENT", label: "Đã gửi" },
  { value: "DISMISSED", label: "Đã bỏ qua" },
  { value: "", label: "Tất cả" },
];
const TYPE = {
  PRICE_DROP: { label: "Giảm giá", badge: "success" },
  RESTOCK: { label: "Có hàng lại", badge: "info" },
  INFO_UPDATE: { label: "Cập nhật thông tin", badge: "neutral" },
};
const STATUS = {
  PENDING_APPROVAL: { label: "Chờ gửi", badge: "warning" },
  SENT: { label: "Đã gửi", badge: "success" },
  DISMISSED: { label: "Đã bỏ qua", badge: "neutral" },
};

/** Thay đổi của đề xuất: giá cũ → mới, tồn cũ → mới, hoặc mô tả thay đổi. */
function Change({ n }) {
  if (n.type === "PRICE_DROP")
    return (
      <div className={styles.change}>
        <span>
          <span className={styles.strike}>{formatVnd(n.oldPrice)}</span> → <strong>{formatVnd(n.newPrice)}</strong>
        </span>
        <span className="caption text-tertiary">{n.summary}</span>
      </div>
    );
  if (n.type === "RESTOCK")
    return (
      <div className={styles.change}>
        <span>
          Tồn {n.oldStock} → <strong>{n.newStock}</strong>
        </span>
      </div>
    );
  return <div className={styles.change}>{n.summary}</div>;
}

/** Ai quyết định, lúc nào, gửi bao nhiêu người (log hiển thị ngay trên danh sách). */
function Decision({ n }) {
  if (n.status === "SENT")
    return (
      <span className={styles.decision}>
        {n.decidedByName} gửi {n.recipientCount} người · {formatDateTime(n.decidedAt)}
      </span>
    );
  if (n.status === "DISMISSED")
    return (
      <span className={styles.decision}>
        {n.decidedByName ? `${n.decidedByName} bỏ qua` : "Hệ thống tự bỏ qua"} · {formatDateTime(n.decidedAt)}
        {n.decisionNote && <div className="caption text-tertiary">{n.decisionNote}</div>}
      </span>
    );
  return null;
}

/** Hộp xem trước email + lời nhắn → bấm gửi cho toàn bộ người theo dõi. */
function SendDialog({ notice, onClose }) {
  const [message, setMessage] = useState("");
  const [previewMessage, setPreviewMessage] = useState("");
  const send = useSendNotice();
  // Xem trước cập nhật sau khi ngừng gõ 500ms.
  useEffect(() => {
    const t = setTimeout(() => setPreviewMessage(message), 500);
    return () => clearTimeout(t);
  }, [message]);
  const { data: html, isFetching } = useNoticePreview(notice.id, previewMessage);

  return (
    <Modal
      open
      width={720}
      onClose={onClose}
      icon="send"
      title={`Gửi thông báo: ${notice.productName}`}
      footer={
        <>
          <Button variant="secondary" onClick={onClose}>
            Huỷ
          </Button>
          <Button
            icon="send"
            loading={send.isPending}
            disabled={notice.watcherCount === 0}
            onClick={() => send.mutate({ id: notice.id, message }, { onSuccess: onClose })}
          >
            Gửi cho tất cả {notice.watcherCount} người theo dõi
          </Button>
        </>
      }
    >
      <div className={admin.stack}>
        <label className="body-sm">
          Lời nhắn thêm vào email (không bắt buộc)
          <textarea
            className={styles.textarea}
            maxLength={1000}
            value={message}
            onChange={(e) => setMessage(e.target.value)}
            placeholder="Ví dụ: Ưu đãi chỉ áp dụng đến hết Chủ nhật."
          />
        </label>
        <div>
          <span className="body-sm text-secondary">Xem trước email{isFetching ? " (đang cập nhật…)" : ""}</span>
          <iframe title="Xem trước email" className={styles.previewFrame} srcDoc={html || ""} sandbox="" />
        </div>
        <p className="caption text-tertiary">
          Email được gửi một lần cho toàn bộ người đang theo dõi. Hệ thống ghi lại người gửi, thời điểm và số người nhận.
        </p>
      </div>
    </Modal>
  );
}

/** CRM – Thông báo sản phẩm: hệ thống đề xuất khi sản phẩm thay đổi, nhân viên quyết định gửi hay bỏ qua. */
export default function CrmNoticesPage() {
  const [tab, setTab] = useState("PENDING_APPROVAL");
  const [sending, setSending] = useState(null);
  const { data: notices = [], isLoading, isFetching, error } = useNotices(tab || undefined);
  const dismiss = useDismissNotice();

  if (isLoading) return <PageLoader />;
  if (error) return <EmptyState icon="lock" title="Không truy cập được CRM" description={error.message} />;

  return (
    <>
      <AdminPageHeader
        title="CRM – Thông báo sản phẩm"
        description="Khi sản phẩm giảm giá ≥ 5%, có hàng lại hoặc đổi thông tin, hệ thống tạo đề xuất. Bấm gửi để email cho toàn bộ người đang theo dõi."
        breadcrumb={
          <Link to="/admin/crm" className="caption text-secondary">
            ← CRM tổng quan
          </Link>
        }
      />
      <Tabs value={tab} onChange={setTab} items={TABS} />

      {notices.length === 0 ? (
        <EmptyState
          icon="bell"
          title={tab === "PENDING_APPROVAL" ? "Không có đề xuất nào đang chờ" : "Chưa có thông báo"}
          description="Đề xuất xuất hiện khi admin sửa giá, nhập hàng hoặc đổi thông tin sản phẩm có người theo dõi."
        />
      ) : (
        <div className={admin.tableWrap} style={{ opacity: isFetching ? 0.6 : 1 }}>
          <table className={admin.table}>
            <thead>
              <tr>
                <th>Sản phẩm</th>
                <th>Loại</th>
                <th>Thay đổi</th>
                <th className={admin.right}>Người theo dõi</th>
                <th>Trạng thái</th>
                <th>Tạo lúc</th>
                <th />
              </tr>
            </thead>
            <tbody>
              {notices.map((n) => (
                <tr key={n.id}>
                  <td>
                    <div className={admin.productCell}>
                      {n.productImageUrl ? <img src={n.productImageUrl} alt="" className={styles.thumb} /> : <span className={styles.thumb} />}
                      <div>
                        <Link to={`/products/${n.productId}`} target="_blank">
                          {n.productName}
                        </Link>
                        <div className="caption text-tertiary">Giá hiện tại {formatVnd(n.currentPrice)}</div>
                      </div>
                    </div>
                  </td>
                  <td>
                    <Badge status={TYPE[n.type]?.badge} icon={false}>
                      {TYPE[n.type]?.label || n.type}
                    </Badge>
                  </td>
                  <td>
                    <Change n={n} />
                  </td>
                  <td className={admin.right}>{n.status === "SENT" ? n.recipientCount : n.watcherCount}</td>
                  <td>
                    <Badge status={STATUS[n.status]?.badge} icon={false}>
                      {STATUS[n.status]?.label}
                    </Badge>
                    <div>
                      <Decision n={n} />
                    </div>
                  </td>
                  <td className={styles.nowrap}>{formatDateTime(n.updatedAt)}</td>
                  <td>
                    {n.status === "PENDING_APPROVAL" && (
                      <div className={admin.toolbar} style={{ flexWrap: "nowrap" }}>
                        <Button size="sm" icon="send" onClick={() => setSending(n)} disabled={n.watcherCount === 0}>
                          Gửi
                        </Button>
                        <Button
                          size="sm"
                          variant="secondary"
                          loading={dismiss.isPending && dismiss.variables?.id === n.id}
                          onClick={() => dismiss.mutate({ id: n.id })}
                        >
                          Bỏ qua
                        </Button>
                      </div>
                    )}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
      {sending && <SendDialog notice={sending} onClose={() => setSending(null)} />}
    </>
  );
}
