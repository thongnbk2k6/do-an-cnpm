import { useQuery, useQueryClient } from "@tanstack/react-query";
import { http, USE_MOCK } from "../../../api/httpClient";
import { useRefreshPricesWhenSaleEnds } from "../hooks/useFlashSale";

const path = "/admin/flash-sales";
const key = ["admin", "flash-sales"];

export const saleApi = {
  save: (id, draft) => id ? http.put(`${path}/${id}`, draft) : http.post(path, draft),
  act: (id, action) => action === "delete" ? http.delete(`${path}/${id}`) : http.post(`${path}/${id}/${action}`),
};

export function useSaleAccess(userId) {
  return useQuery({ queryKey: [...key, "access", userId], queryFn: () => http.get(path + "/access"),
    enabled: !!userId && !USE_MOCK, retry: false });
}

export function useSaleList(status) {
  return useQuery({ queryKey: [...key, "list", status || ""], queryFn: () => http.get(path, { params: { status } }),
    refetchInterval: 15000 });
}

export function useSaleDetail(id) {
  return useQuery({ queryKey: [...key, "detail", id], queryFn: () => http.get(`${path}/${id}`),
    enabled: !!id, refetchInterval: 15000, retry: false });
}

export function useSaleChanged() {
  const qc = useQueryClient();
  const refreshPrices = useRefreshPricesWhenSaleEnds();
  return (result, publicChange = false) => {
    if (result) qc.setQueryData([...key, "detail", result.campaign.id], result);
    qc.invalidateQueries({ queryKey: [...key, "list"] });
    if (publicChange) refreshPrices();
  };
}
