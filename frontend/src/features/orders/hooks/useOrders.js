import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { orderApi } from "../../../api/orderApi";
import { useToast } from "../../../components/ui/Toast/ToastContext";

export function useMyOrders() {
  return useQuery({ queryKey: ["orders", "mine"], queryFn: () => orderApi.list({ page: 0, size: 100 }), select: (d) => d.items });
}

export function useMyOrder(id) {
  return useQuery({ queryKey: ["order", id], queryFn: () => orderApi.get(id), enabled: !!id });
}

export function useCancelOrder() {
  const qc = useQueryClient();
  const toast = useToast();
  return useMutation({
    mutationFn: ({ id, reason }) => orderApi.requestCancel(id, reason),
    onSuccess: (order) => {
      qc.setQueryData(["order", order.orderId], order);
      qc.invalidateQueries({ queryKey: ["orders"] });
      toast.success(order.status === "CANCELLED" ? "Đã hủy đơn hàng" : "Đã gửi yêu cầu hủy, chờ cửa hàng xác nhận");
    },
    onError: (e) => toast.error(e.message),
  });
}

/** Các bước theo dõi đơn (map từ OrderStatus backend). */
export const TIMELINE = ["Đã đặt hàng", "Đã xác nhận", "Đang chuẩn bị / giao", "Đã giao"];
export function timelineIndex(status) {
  return { CONFIRMED: 1, ON_HOLD: 1, PROCESSING: 2, CANCEL_REQUESTED: 2, DELIVERED: 3 }[status] ?? 0;
}
export const canCancel = (status) => ["CONFIRMED", "PROCESSING"].includes(status);
