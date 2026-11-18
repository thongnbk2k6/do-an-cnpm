import { useCallback } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useLocation, useNavigate } from "react-router-dom";
import { buildApi } from "../../../api/buildApi";
import { useAuth } from "../../auth/AuthContext";
import { useToast } from "../../../components/ui/Toast/ToastContext";
import { CART_KEY } from "../../cart/hooks/useCart";
import { useAllProducts } from "../../catalog/hooks/useCatalog";
import { selectedFromBuild } from "../compatibility";

const CURRENT_KEY = "smartpc-current-build";

export const currentBuildStore = {
  get: () => {
    try {
      return localStorage.getItem(CURRENT_KEY);
    } catch {
      return null;
    }
  },
  set: (id) => {
    try {
      if (id) localStorage.setItem(CURRENT_KEY, id);
      else localStorage.removeItem(CURRENT_KEY);
    } catch {
      /* ignore */
    }
  },
};

export const buildKey = (id) => ["build", id];

export function useBuild(buildId) {
  const { isAuthenticated } = useAuth();
  return useQuery({
    queryKey: buildKey(buildId),
    queryFn: () => buildApi.get(buildId),
    enabled: isAuthenticated && !!buildId,
    retry: false,
  });
}

export function useBuilds() {
  const { isAuthenticated } = useAuth();
  return useQuery({ queryKey: ["builds"], queryFn: buildApi.list, enabled: isAuthenticated });
}

/** Các thao tác trên build: chọn/bỏ linh kiện, thêm vào giỏ, xoá, đổi tên. */
export function useBuildActions() {
  const qc = useQueryClient();
  const toast = useToast();
  const setBuild = (b) => {
    qc.setQueryData(buildKey(b.buildId), b);
    qc.invalidateQueries({ queryKey: ["builds"] });
  };
  const onError = (e) => toast.error(e.message);

  const ensureBuild = useCallback(async () => {
    const existing = currentBuildStore.get();
    if (existing) {
      try {
        return await qc.fetchQuery({ queryKey: buildKey(existing), queryFn: () => buildApi.get(existing) });
      } catch {
        currentBuildStore.set(null);
      }
    }
    const created = await buildApi.create({ name: "Cấu hình của tôi" });
    currentBuildStore.set(created.buildId);
    qc.setQueryData(buildKey(created.buildId), created);
    return created;
  }, [qc]);

  const select = useMutation({
    mutationFn: async ({ buildId, productId, quantity = 1 }) => {
      const id = buildId || (await ensureBuild()).buildId;
      return buildApi.selectItem(id, productId, quantity);
    },
    onSuccess: setBuild,
    onError,
  });
  const remove = useMutation({
    mutationFn: ({ buildId, productId }) => buildApi.removeItem(buildId, productId),
    onSuccess: setBuild,
    onError,
  });
  const rename = useMutation({
    mutationFn: ({ buildId, name }) => buildApi.update(buildId, { name }),
    onSuccess: setBuild,
    onError,
  });
  const updateBudget = useMutation({
    mutationFn: ({ buildId, targetBudget }) => buildApi.update(buildId, { targetBudget }),
    onSuccess: setBuild,
    onError,
  });
  const addToCart = useMutation({
    mutationFn: (buildId) => buildApi.addToCart(buildId),
    onSuccess: (cart) => qc.setQueryData(CART_KEY, cart),
    onError,
  });
  const destroy = useMutation({
    mutationFn: (buildId) => buildApi.remove(buildId),
    onSuccess: (_, buildId) => {
      if (currentBuildStore.get() === buildId) currentBuildStore.set(null);
      qc.removeQueries({ queryKey: buildKey(buildId) });
      qc.invalidateQueries({ queryKey: ["builds"] });
    },
    onError,
  });
  const create = useMutation({
    mutationFn: (data) => buildApi.create(data),
    onSuccess: (b) => {
      currentBuildStore.set(b.buildId);
      setBuild(b);
    },
    onError,
  });

  return { ensureBuild, select, remove, rename, updateBudget, addToCart, destroy, create };
}

/** Nút "Thêm vào build" trên product card / trang chi tiết. */
export function useAddToBuild() {
  const { isAuthenticated } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const toast = useToast();
  const { select } = useBuildActions();
  const add = (product) => {
    if (!isAuthenticated) {
      toast.info("Vui lòng đăng nhập để lưu cấu hình");
      navigate(`/login?redirect=${encodeURIComponent(location.pathname + location.search)}`);
      return;
    }
    select.mutate(
      { buildId: currentBuildStore.get(), productId: product.id },
      {
        onSuccess: () =>
          toast.success(`Đã thêm ${product.name} vào build`, { action: { label: "Mở Builder", to: "/builder" } }),
      }
    );
  };
  return { add, isPending: select.isPending, pendingId: select.variables?.productId };
}

/** Build hiện tại + map {category: product đầy đủ spec}. */
export function useCurrentBuildSelection() {
  const buildId = currentBuildStore.get();
  const build = useBuild(buildId);
  const all = useAllProducts();
  const selected = selectedFromBuild(build.data, all.data);
  return { buildId, build: build.data, selected, hasSelection: Object.keys(selected).length > 0 };
}
