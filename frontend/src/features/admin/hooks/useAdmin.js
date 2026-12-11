import { keepPreviousData, useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { adminApi } from "../../../api/adminApi";
import { useToast } from "../../../components/ui/Toast/ToastContext";

export const useAdminProducts = (params) =>
  useQuery({ queryKey: ["admin", "products", params], queryFn: () => adminApi.listProducts(params), placeholderData: keepPreviousData });
export const useAdminOrders = (params) => useQuery({ queryKey: ["admin", "orders", params], queryFn: () => adminApi.listOrders(params), placeholderData: keepPreviousData });
export const useAllAdminProducts = (params) => useQuery({ queryKey: ["admin", "products", "all", params], queryFn: () => adminApi.listAllProducts(params), placeholderData: keepPreviousData });
export const useAllAdminOrders = (params) => useQuery({ queryKey: ["admin", "orders", "all", params], queryFn: () => adminApi.listAllOrders(params), placeholderData: keepPreviousData });
/** API-85: đơn khách vừa xác nhận đã nhận hàng (7 ngày gần nhất). */
export const useReceiptConfirmations = () =>
  useQuery({ queryKey: ["admin", "receipt-confirmations"], queryFn: () => adminApi.receiptConfirmations({ limit: 20 }) });
export const useAdminOrder = (id) => useQuery({ queryKey: ["admin", "order", id], queryFn: () => adminApi.getOrder(id), enabled: !!id });
export const useInventoryReport = (params) => useQuery({ queryKey: ["admin", "inventory", params], queryFn: () => adminApi.inventoryReport(params) });
export const useSalesReport = (range) => useQuery({ queryKey: ["admin", "sales", range], queryFn: () => adminApi.salesReport(range) });
export const useStaff = (params) => useQuery({ queryKey: ["admin", "staff", params], queryFn: () => adminApi.listStaff(params) });
export const useCompatibilityRules = () =>
  useQuery({ queryKey: ["admin", "compatibility-rules"], queryFn: () => adminApi.listCompatibilityRules() });
export const useRuleSpecOptions = () =>
  useQuery({ queryKey: ["admin", "compatibility-rules", "spec-options"], queryFn: () => adminApi.ruleSpecOptions(), staleTime: 5 * 60 * 1000 });
export const usePaymentReviews = (params) =>
  useQuery({ queryKey: ["admin", "payment-reviews", params], queryFn: () => adminApi.listPaymentReviews(params) });
export const useAudit = (params) => useQuery({ queryKey: ["admin", "audit", params], queryFn: () => adminApi.listAudit(params) });

/** Mutation admin chung: báo toast + làm mới mọi query admin. */
export function useAdminMutation(fn, successMessage) {
  const qc = useQueryClient();
  const toast = useToast();
  return useMutation({
    mutationFn: fn,
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ["admin"] });
      qc.invalidateQueries({ queryKey: ["products"] });
      qc.invalidateQueries({ queryKey: ["product"] });
      if (successMessage) toast.success(successMessage);
    },
    onError: (e) => toast.error(e.message),
  });
}

/** Ngày dạng YYYY-MM-DD cho tham số from/to của báo cáo. */
export const isoDate = (d) => d.toISOString().slice(0, 10);
