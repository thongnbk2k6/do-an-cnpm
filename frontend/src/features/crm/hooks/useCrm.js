import { keepPreviousData, useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { campaignApi, crmApi, noticeApi } from "../../../api/crmApi";
import { useToast } from "../../../components/ui/Toast/ToastContext";

/** Có quyền CRM_MARKETING không (ẩn/hiện menu). Lỗi → coi như không có quyền. */
export const useCrmAccess = (enabled = true) =>
  useQuery({ queryKey: ["crm", "access"], queryFn: crmApi.access, enabled, staleTime: 5 * 60 * 1000, retry: false });

export const useCrmOverview = () => useQuery({ queryKey: ["crm", "overview"], queryFn: crmApi.overview });

export const useCrmDashboard = (days) =>
  useQuery({ queryKey: ["crm", "dashboard", days], queryFn: () => crmApi.dashboard(days), placeholderData: keepPreviousData });

export const useCrmTopProducts = (params) =>
  useQuery({ queryKey: ["crm", "top-products", params], queryFn: () => crmApi.topProducts(params), placeholderData: keepPreviousData });

export const useCrmCustomers = (params) =>
  useQuery({ queryKey: ["crm", "customers", params], queryFn: () => crmApi.customers(params), placeholderData: keepPreviousData });

export const useCrmCustomer = (id) => useQuery({ queryKey: ["crm", "customer", id], queryFn: () => crmApi.customer(id), enabled: !!id });

export const useCrmStaff = () => useQuery({ queryKey: ["crm", "staff"], queryFn: crmApi.staff, staleTime: 5 * 60 * 1000 });

/** Mutation CRM chung: báo toast + làm mới mọi query CRM. */
function useCrmMutation(fn, successMessage) {
  const qc = useQueryClient();
  const toast = useToast();
  return useMutation({
    mutationFn: fn,
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ["crm"] });
      if (successMessage) toast.success(successMessage);
    },
    onError: (e) => toast.error(e.message),
  });
}

export const useAssignStaff = () => useCrmMutation(({ customerId, staffId }) => crmApi.assign(customerId, staffId), "Đã cập nhật nhân viên phụ trách");
export const useRefreshProfiles = () => useCrmMutation(() => crmApi.refreshProfiles(), "Đã cập nhật giai đoạn khách hàng");

// ---------------------------------------------------------------- thông báo sản phẩm
export const useNotices = (status) =>
  useQuery({ queryKey: ["crm", "notices", status || "ALL"], queryFn: () => noticeApi.list(status), placeholderData: keepPreviousData });

export const useNoticePreview = (id, message) =>
  useQuery({ queryKey: ["crm", "notice-preview", id, message], queryFn: () => noticeApi.preview(id, message), enabled: !!id });

export const useSendNotice = () =>
  useCrmMutation(({ id, message }) => noticeApi.send(id, message), "Đã gửi email cho toàn bộ người theo dõi");
export const useDismissNotice = () => useCrmMutation(({ id, message }) => noticeApi.dismiss(id, message), "Đã bỏ qua đề xuất");

// ---------------------------------------------------------------- chiến dịch email gợi ý
export const useCampaigns = (status) =>
  useQuery({ queryKey: ["crm", "campaigns", status || "ALL"], queryFn: () => campaignApi.list(status), placeholderData: keepPreviousData });

export const useCampaign = (id) => useQuery({ queryKey: ["crm", "campaign", id], queryFn: () => campaignApi.detail(id), enabled: !!id });

export const useCampaignPreview = (id, message) =>
  useQuery({ queryKey: ["crm", "campaign-preview", id, message], queryFn: () => campaignApi.preview(id, message), enabled: !!id });

export const useGenerateCampaigns = () => useCrmMutation(() => campaignApi.generate(), "Đã quét xong, danh sách chiến dịch đã cập nhật");
export const useSendCampaign = () => useCrmMutation(({ id, message }) => campaignApi.send(id, message));
export const useDismissCampaign = () => useCrmMutation(({ id, message }) => campaignApi.dismiss(id, message), "Đã bỏ qua chiến dịch");

export const useCustomerEmails = (customerId) =>
  useQuery({ queryKey: ["crm", "customer-emails", customerId], queryFn: () => campaignApi.customerEmails(customerId), enabled: !!customerId });
