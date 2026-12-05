import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { watchApi } from "../../../api/watchApi";
import { USE_MOCK } from "../../../api/httpClient";
import { useAuth } from "../../auth/AuthContext";
import { useToast } from "../../../components/ui/Toast/ToastContext";

/** Chỉ khách hàng (không phải staff) và không ở chế độ mock mới dùng được tính năng theo dõi. */
export function useCanWatch() {
  const { user } = useAuth();
  return !USE_MOCK && user?.role === "CUSTOMER";
}

export const useWatchStatus = (productId) => {
  const enabled = useCanWatch() && !!productId;
  return useQuery({ queryKey: ["watch", productId], queryFn: () => watchApi.status(productId), enabled });
};

export const useWatches = () => useQuery({ queryKey: ["watch", "list"], queryFn: watchApi.list, enabled: useCanWatch() });

export const useMarketingPreference = () =>
  useQuery({ queryKey: ["marketing"], queryFn: watchApi.marketing, enabled: useCanWatch() });

/** Theo dõi / bỏ theo dõi; tuỳ chọn bật nhận email marketing cùng lúc (từ popup). */
export function useToggleWatch() {
  const qc = useQueryClient();
  const toast = useToast();
  return useMutation({
    mutationFn: async ({ productId, watch, optIn }) => {
      if (watch) await watchApi.watch(productId);
      else await watchApi.unwatch(productId);
      if (optIn) await watchApi.setMarketing(true);
      return { watch };
    },
    onSuccess: ({ watch }) => {
      qc.invalidateQueries({ queryKey: ["watch"] });
      qc.invalidateQueries({ queryKey: ["marketing"] });
      toast.success(watch ? "Đã theo dõi – chúng tôi sẽ email khi giảm giá hoặc có hàng" : "Đã bỏ theo dõi sản phẩm");
    },
    onError: (e) => toast.error(e.message),
  });
}

export function useSetMarketing() {
  const qc = useQueryClient();
  const toast = useToast();
  return useMutation({
    mutationFn: (optIn) => watchApi.setMarketing(optIn),
    onSuccess: (data) => {
      qc.setQueryData(["marketing"], data);
      toast.success(data.marketingOptIn ? "Đã bật nhận gợi ý & ưu đãi qua email" : "Đã tắt nhận email gợi ý & ưu đãi");
    },
    onError: (e) => toast.error(e.message),
  });
}
