import { useEffect, useMemo, useRef, useState } from "react";
import { useQueryClient } from "@tanstack/react-query";
import { buildApi } from "../../../api/buildApi";
import { useAuth } from "../../auth/AuthContext";
import { useAllProducts } from "../../catalog/hooks/useCatalog";
import { displayPrice } from "../../flashsale/pricing";
import { BUILD_SLOTS, CATEGORY_META } from "../../../utils/constants";
import { estimateWattage, incompatibilityReason } from "../compatibility";
import { buildKey, currentBuildStore, useBuild, useBuildActions } from "./useBuilder";

const DRAFT_KEY = "smartpc-build-draft";
const readDraft = () => {
  try {
    return JSON.parse(localStorage.getItem(DRAFT_KEY) || "null") || { name: "Cấu hình của tôi", targetBudget: null, items: {} };
  } catch {
    return { name: "Cấu hình của tôi", targetBudget: null, items: {} };
  }
};
const writeDraft = (d) => {
  try {
    if (d) localStorage.setItem(DRAFT_KEY, JSON.stringify(d));
    else localStorage.removeItem(DRAFT_KEY);
  } catch {
    /* ignore */
  }
};

/** Ghi đè nháp của khách (dùng khi áp dụng build do AI tạo mà chưa đăng nhập). items: {category: productId} */
export function saveGuestDraft({ name, targetBudget = null, items }) {
  writeDraft({ name, targetBudget, items });
}

/** Lỗi chặn (đỏ) vs cảnh báo (vàng) theo category của linh kiện có vấn đề. */
const WARNING_CATEGORIES = ["PSU", "GPU", "COOLER"];

/**
 * Build đang làm việc trong BLD-01.
 * - Đã đăng nhập: build trên server (buildApi), id lưu ở currentBuildStore.
 * - Khách: nháp trong localStorage; khi đăng nhập sẽ tự đẩy lên server.
 * buildId truyền vào (VD từ "Build đã lưu") sẽ được mở thay cho build hiện tại.
 */
export function useWorkingBuild(openBuildId) {
  const { isAuthenticated } = useAuth();
  const qc = useQueryClient();
  const actions = useBuildActions();
  const { data: products = [], isLoading: productsLoading } = useAllProducts();
  const [draft, setDraft] = useState(readDraft);
  const [buildId, setBuildId] = useState(openBuildId || currentBuildStore.get());
  const server = useBuild(isAuthenticated ? buildId : null);
  const syncing = useRef(false);

  useEffect(() => {
    if (openBuildId) {
      currentBuildStore.set(openBuildId);
      setBuildId(openBuildId);
    }
  }, [openBuildId]);

  // Build trên server bị xoá / không tồn tại -> bỏ id
  useEffect(() => {
    if (server.isError) {
      currentBuildStore.set(null);
      setBuildId(null);
    }
  }, [server.isError]);

  // Đồng bộ nháp của khách lên server sau khi đăng nhập
  useEffect(() => {
    const entries = Object.values(draft.items);
    if (!isAuthenticated || !entries.length || syncing.current) return;
    syncing.current = true;
    (async () => {
      try {
        let b = buildId ? await buildApi.get(buildId).catch(() => null) : null;
        if (!b) b = await buildApi.create({ name: draft.name, targetBudget: draft.targetBudget });
        for (const productId of entries) b = await buildApi.selectItem(b.buildId, productId, 1);
        currentBuildStore.set(b.buildId);
        qc.setQueryData(buildKey(b.buildId), b);
        setBuildId(b.buildId);
        writeDraft(null);
        setDraft(readDraft());
      } finally {
        syncing.current = false;
      }
    })();
  }, [isAuthenticated, draft, buildId, qc]);

  const byId = useMemo(() => Object.fromEntries(products.map((p) => [p.id, p])), [products]);

  /** {category: ProductResponse đầy đủ} */
  const selected = useMemo(() => {
    const map = {};
    if (isAuthenticated && server.data) {
      server.data.items.forEach((i) => {
        map[i.category] = { ...(byId[i.productId] || { id: i.productId, name: i.name, category: i.category, specifications: {}, availableQuantity: i.availableQuantity, active: i.active }),
          price: i.originalPrice ?? i.price, flashSale: i.flashSale, quantity: i.quantity };
      });
    } else if (!isAuthenticated) {
      Object.entries(draft.items).forEach(([cat, id]) => byId[id] && (map[cat] = byId[id]));
    }
    return map;
  }, [isAuthenticated, server.data, draft.items, byId]);

  /** Trạng thái từng slot: empty | selected | error | warning + message */
  const slots = useMemo(
    () =>
      BUILD_SLOTS.map((cat) => {
        const product = selected[cat];
        const meta = CATEGORY_META[cat];
        if (!product) return { category: cat, meta, state: "empty" };
        const others = { ...selected };
        delete others[cat];
        const reason = incompatibilityReason(product, others);
        const unavailable = product.active === false || product.availableQuantity <= 0;
        if (reason) return { category: cat, meta, product, state: WARNING_CATEGORIES.includes(cat) ? "warning" : "error", message: reason };
        if (unavailable) return { category: cat, meta, product, state: "warning", message: "Sản phẩm đã hết hàng hoặc ngừng kinh doanh." };
        return { category: cat, meta, product, state: "selected" };
      }),
    [selected]
  );

  const name = isAuthenticated ? server.data?.name || draft.name : draft.name;
  const targetBudget = (isAuthenticated ? server.data?.targetBudget : draft.targetBudget) ?? null;
  const total = isAuthenticated && server.data ? server.data.total : Object.values(selected).reduce((s, p) => s + (displayPrice(p).price || 0), 0);
  const errors = slots.filter((s) => s.state === "error");
  const warnings = slots.filter((s) => s.state === "warning");
  const missingRequired = slots.filter((s) => s.state === "empty" && s.meta.required);
  const psu = selected.PSU?.specifications?.wattage || null;

  const select = (product) => {
    if (!isAuthenticated) {
      const next = { ...draft, items: { ...draft.items, [product.category]: product.id } };
      writeDraft(next);
      setDraft(next);
      return Promise.resolve();
    }
    const selectOnBuild = async () => {
      const id = buildId || (await actions.create.mutateAsync({ name: draft.name, targetBudget: draft.targetBudget })).buildId;
      return actions.select.mutateAsync({ buildId: id, productId: product.id });
    };
    return selectOnBuild().then((b) => {
      currentBuildStore.set(b.buildId);
      setBuildId(b.buildId);
    });
  };
  const remove = (category) => {
    if (!isAuthenticated) {
      const items = { ...draft.items };
      delete items[category];
      const next = { ...draft, items };
      writeDraft(next);
      setDraft(next);
      return;
    }
    const p = selected[category];
    if (p) actions.remove.mutate({ buildId, productId: p.id });
  };
  const rename = (newName) => {
    if (!isAuthenticated || !buildId) {
      const next = { ...draft, name: newName };
      writeDraft(next);
      setDraft(next);
      return;
    }
    actions.rename.mutate({ buildId, name: newName });
  };
  const setBudget = (value) => {
    if (!isAuthenticated || !buildId) {
      const next = { ...draft, targetBudget: value };
      writeDraft(next);
      setDraft(next);
      return;
    }
    actions.updateBudget.mutate({ buildId, targetBudget: value });
  };
  const startNew = () => {
    currentBuildStore.set(null);
    setBuildId(null);
    writeDraft(null);
    setDraft(readDraft());
  };

  return {
    isGuest: !isAuthenticated,
    isLoading: productsLoading || (isAuthenticated && !!buildId && server.isLoading),
    buildId,
    serverBuild: server.data,
    updatedAt: server.data?.updatedAt,
    name,
    targetBudget,
    selected,
    slots,
    products,
    total,
    errors,
    warnings,
    missingRequired,
    wattage: estimateWattage(selected),
    psuWattage: psu,
    canCheckout: Object.keys(selected).length > 0 && !errors.length && !missingRequired.length,
    select,
    remove,
    rename,
    setBudget,
    startNew,
    addToCart: () => actions.addToCart.mutateAsync(buildId),
    addingToCart: actions.addToCart.isPending,
    selecting: actions.select.isPending,
  };
}
