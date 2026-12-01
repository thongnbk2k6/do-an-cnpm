import { useState } from "react";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import { orderApi } from "../../../api/orderApi";
import Button from "../../../components/ui/Button/Button";
import Modal from "../../../components/ui/Modal/Modal";
import { useToast } from "../../../components/ui/Toast/ToastContext";
import { submitSepayForm } from "../../checkout/submitSepayForm";
import { useCancelOrder } from "../hooks/useOrders";

export default function SepayOrderActions({ order }) {
  const queryClient = useQueryClient();
  const toast = useToast();
  const [cancelOpen, setCancelOpen] = useState(false);
  const cancel = useCancelOrder();
  const retry = useMutation({
    mutationFn: () => orderApi.retryPayment(order.orderId, order.payment.paymentId),
    onSuccess: ({ checkout }) => {
      queryClient.invalidateQueries({ queryKey: ["order", order.orderId] });
      try {
        submitSepayForm(checkout);
      } catch {
        toast.error("Không thể mở trang thanh toán SePay. Vui lòng thử lại.");
      }
    },
    onError: (error) => {
      queryClient.invalidateQueries({ queryKey: ["order", order.orderId] });
      toast.error(error.message);
    },
  });

  if (!order.payment?.paymentId) return null;
  const busy = retry.isPending || cancel.isPending;

  return (
    <>
      <Button disabled={busy} loading={retry.isPending} onClick={() => retry.mutate()}>
        Thanh toán lại
      </Button>
      <Button variant="outline" disabled={busy} onClick={() => setCancelOpen(true)}>
        Hủy đơn
      </Button>
      <Modal
        open={cancelOpen}
        onClose={() => {
          if (!cancel.isPending) setCancelOpen(false);
        }}
        title="Hủy đơn hàng?"
        tone="warning"
        footer={
          <>
            <Button variant="secondary" disabled={busy} onClick={() => setCancelOpen(false)}>Giữ đơn</Button>
            <Button variant="danger" loading={cancel.isPending} onClick={() => {
              cancel.mutate({ id: order.orderId }, { onSuccess: () => setCancelOpen(false) });
            }}>
              Xác nhận hủy đơn
            </Button>
          </>
        }
      >
        <p>Hệ thống sẽ kiểm tra giao dịch với SePay trước khi hủy đơn và giải phóng hàng đang giữ.</p>
      </Modal>
    </>
  );
}
