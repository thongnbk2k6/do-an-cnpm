import { keepPreviousData, useQuery } from "@tanstack/react-query";
import { catalogApi } from "../../../api/catalogApi";

export function useCategories() {
  return useQuery({ queryKey: ["categories"], queryFn: catalogApi.listCategories, staleTime: 10 * 60 * 1000 });
}

/** params giống backend: {keyword, category, brand, minPrice, maxPrice, inStock, page, size, sort} */
export function useProducts(params, options = {}) {
  return useQuery({
    queryKey: ["products", params],
    queryFn: () => catalogApi.listProducts(params),
    placeholderData: keepPreviousData,
    ...options,
  });
}

export function useProduct(id) {
  return useQuery({ queryKey: ["product", id], queryFn: () => catalogApi.getProduct(id), enabled: !!id });
}

/** Toàn bộ catalog (dùng cho lọc theo spec / kiểm tra tương thích phía client). */
export function useAllProducts(params = {}) {
  return useQuery({
    queryKey: ["products", "all", params],
    queryFn: () => catalogApi.listAllProducts(params),
    select: (d) => d.items,
    staleTime: 60 * 1000,
  });
}
