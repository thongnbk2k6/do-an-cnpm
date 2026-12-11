import { useEffect, useState } from "react";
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
    onError: (e, { id }) => {
      qc.invalidateQueries({ queryKey: ["order", id] });
      toast.error(e.message);
    },
  });
}

export function useSepayOrderExpired(order) {
  const [observedAt, setObservedAt] = useState(Date.now);
  const deadline = order?.paymentMethod === "SEPAY" && order.status === "PENDING_PAYMENT"
    ? Date.parse(order.reservedUntil)
    : NaN;

  useEffect(() => {
    if (!Number.isFinite(deadline) || deadline <= observedAt) return;
    const delay = Math.min(Math.max(0, deadline - Date.now()), 2_147_483_647);
    const timer = window.setTimeout(() => setObservedAt(Date.now()), delay);
    return () => window.clearTimeout(timer);
  }, [deadline, observedAt]);

  return (order?.paymentMethod === "SEPAY" && order.status === "CANCELLED" && order.payment?.status === "EXPIRED")
    || deadline <= Math.max(observedAt, Date.now());
}

export function useConfirmReceipt() {
  const qc = useQueryClient();
  const toast = useToast();
  return useMutation({
    mutationFn: (id) => orderApi.confirmReceipt(id),
    onSuccess: (order) => {
      qc.setQueryData(["order", order.orderId], order);
      qc.invalidateQueries({ queryKey: ["orders"] });
      toast.success("Cảm ơn bạn! Đơn hàng đã hoàn thành.");
    },
    onError: (e, id) => {
      qc.invalidateQueries({ queryKey: ["order", id] });
      toast.error(e.message);
    },
  });
}

/** Các bước theo dõi đơn (map từ OrderStatus backend). */
export const TIMELINE = ["Đã đặt hàng", "Đã xác nhận", "Đang chuẩn bị", "Chờ lấy hàng", "Đang giao", "Đã giao", "Hoàn thành"];
export function timelineIndex(status) {
  return {
    CONFIRMED: 1, ON_HOLD: 1,
    PROCESSING: 2, CANCEL_REQUESTED: 2,
    READY_TO_SHIP: 3,
    SHIPPING: 4, DELIVERY_FAILED: 4,
    DELIVERED: 5,
    COMPLETED: 6,
  }[status] ?? 0;
}

/** Mốc thời gian hiển thị dưới từng bước timeline (nếu backend có). */
export function timelineTime(order, index) {
  return [order.createdAt, null, null, null, order.shipment?.shippedAt, order.deliveredAt, order.completedAt][index] ?? null;
}
export const canCancel = (status) => ["CONFIRMED", "PROCESSING", "ON_HOLD"].includes(status);
