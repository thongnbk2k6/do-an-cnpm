import { useState } from "react";
import { Link } from "react-router-dom";
import Button from "../../../../components/ui/Button/Button";
import Badge from "../../../../components/ui/Badge/Badge";
import Input from "../../../../components/ui/Input/Input";
import Modal from "../../../../components/ui/Modal/Modal";
import { Card, EmptyState, Tabs } from "../../../../components/ui/misc/misc";
import { PageLoader } from "../../../../components/ui/Spinner/Spinner";
import { AdminPageHeader } from "../../../../components/layout/AdminLayout/AdminLayout";
import { adminApi } from "../../../../api/adminApi";
import { formatDateTime, formatVnd, orderCode } from "../../../../utils/format";
import { useAdminMutation, usePaymentReviews } from "../../hooks/useAdmin";
import styles from "../../components/admin.module.css";

/** Lý do SePay báo về mà hệ thống không tự áp dụng được (SepayPaymentService). */
export const REVIEW_REASONS = {
  CAPTURE_NOT_APPLIED: "Khách trả tiền sau khi đơn đã hết hạn / bị hủy",
  CAPTURE_MISMATCH: "Số tiền hoặc thông tin giao dịch không khớp",
  TRANSACTION_CONFLICT: "Giao dịch trùng với một thanh toán khác",
  VOID_REQUIRES_REVIEW: "SePay báo giao dịch bị hủy (void)",
};

const TABS = [
  { value: "OPEN", label: "Cần xử lý" },
  { value: "RESOLVED", label: "Đã xử lý" },
];

/** Thanh toán SePay cần nhân viên xem lại: chuyển khoản trả khách rồi ghi mã giao dịch, hoặc đóng kèm ghi chú. */
export default function PaymentReviewsPage() {
  const [status, setStatus] = useState("OPEN");
  const { data, isLoading, error } = usePaymentReviews({ status, page: 0, size: 100 });
  const [resolving, setResolving] = useState(null); // { review, action }
  const [reference, setReference] = useState("");
  const resolve = useAdminMutation(
    ({ id, action, reference: ref }) => adminApi.resolvePaymentReview(id, { action, reference: ref }),
    "Đã xử lý thanh toán"
  );

  const close = () => {
    setResolving(null);
    setReference("");
  };
  const submit = () =>
    resolve.mutate({ id: resolving.review.id, action: resolving.action, reference: reference.trim() }, { onSuccess: close });

  if (isLoading) return <PageLoader />;
  const rows = data?.items || [];
  const refunding = resolving?.action === "REFUNDED";

  return (
    <>
      <AdminPageHeader
        title="Thanh toán cần xử lý"
        description="Khoản SePay không tự áp dụng được vào đơn. Chuyển khoản trả khách rồi ghi mã giao dịch, hoặc đóng khi không cần hoàn tiền."
      />
      <Tabs value={status} onChange={setStatus} items={TABS} />
      {error || !rows.length ? (
        <Card>
          <EmptyState
            icon="shield"
            title={error ? "Không tải được danh sách" : status === "OPEN" ? "Không có khoản nào cần xử lý" : "Chưa có khoản nào được xử lý"}
            description={error?.message || "Khoản trả trễ hoặc sai lệch từ SePay sẽ xuất hiện tại đây."}
          />
        </Card>
      ) : (
        <div className={styles.tableWrap}>
          <table className={styles.table}>
            <thead>
              <tr>
                <th>Thời gian</th>
                <th>Đơn</th>
                <th>Khách</th>
                <th>Lý do</th>
                <th>Số tiền</th>
                <th>Mã giao dịch SePay</th>
                <th>{status === "OPEN" ? "Xử lý" : "Kết quả"}</th>
              </tr>
            </thead>
            <tbody>
              {rows.map((r) => (
                <tr key={r.id}>
                  <td>{formatDateTime(r.createdAt)}</td>
                  <td>
                    <Link to={`/admin/orders/${r.orderId}`}>{orderCode(r)}</Link>
                  </td>
                  <td>
                    {r.recipientName}
                    <br />
                    <span className={styles.mono}>{r.phone}</span>
                  </td>
                  <td>{REVIEW_REASONS[r.reason] || r.reason}</td>
                  <td>{formatVnd(r.observedAmount ?? r.paymentAmount)}</td>
                  <td className={styles.mono}>{r.observationRef}</td>
                  <td>
                    {r.resolution ? (
                      <>
                        <Badge status={r.resolution === "REFUNDED" ? "success" : "neutral"}>
                          {r.resolution === "REFUNDED" ? "Đã hoàn tiền" : "Không cần hoàn"}
                        </Badge>
                        <div className={styles.mono}>{r.resolutionRef}</div>
                        <div>{formatDateTime(r.resolvedAt)}</div>
                      </>
                    ) : (
                      <div style={{ display: "flex", gap: 8, flexWrap: "wrap" }}>
                        <Button size="sm" onClick={() => setResolving({ review: r, action: "REFUNDED" })}>
                          Đã hoàn tiền
                        </Button>
                        <Button size="sm" variant="secondary" onClick={() => setResolving({ review: r, action: "NO_ACTION" })}>
                          Không cần hoàn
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

      {resolving && (
        <Modal
          open
          onClose={close}
          title={refunding ? "Xác nhận đã hoàn tiền" : "Đóng không hoàn tiền"}
          footer={
            <>
              <Button variant="secondary" onClick={close}>
                Hủy
              </Button>
              <Button onClick={submit} disabled={!reference.trim()} loading={resolve.isPending}>
                Xác nhận
              </Button>
            </>
          }
        >
          <p>
            {refunding
              ? `Chuyển khoản trả ${formatVnd(resolving.review.observedAmount ?? resolving.review.paymentAmount)} cho ${resolving.review.recipientName} (${resolving.review.phone}) rồi nhập mã giao dịch ngân hàng.`
              : "Ghi lý do không cần hoàn tiền (ví dụ: ngân hàng đã tự trả lại cho khách)."}
          </p>
          <Input
            label={refunding ? "Mã giao dịch chuyển khoản" : "Ghi chú"}
            value={reference}
            maxLength={refunding ? 128 : 255}
            onChange={(e) => setReference(e.target.value)}
          />
        </Modal>
      )}
    </>
  );
}
