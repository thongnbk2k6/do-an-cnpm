import { useCallback, useEffect, useMemo, useState } from "react";

/**
 * Sản phẩm trong giỏ được chọn để thanh toán, lưu ở sessionStorage để F5 / chuyển sang checkout không mất.
 * - selected: id đang được chọn; known: id đã từng thấy trong giỏ.
 * - Sản phẩm mới thêm vào giỏ (chưa có trong known) tự được chọn; lần đầu vào giỏ = chọn tất cả.
 * - Sản phẩm hết hàng / ngừng bán không bao giờ nằm trong danh sách thanh toán (nhưng lựa chọn được giữ,
 *   có hàng lại thì tự quay về trạng thái đã chọn).
 */
const KEY = "smartpc-cart-selection";
const EMPTY = { selected: new Set(), known: new Set() };

function read() {
  try {
    const raw = JSON.parse(sessionStorage.getItem(KEY) || "null");
    if (raw && Array.isArray(raw.selected) && Array.isArray(raw.known)) return { selected: new Set(raw.selected), known: new Set(raw.known) };
  } catch {
    /* sessionStorage bị chặn hoặc dữ liệu hỏng → bắt đầu lại */
  }
  return null;
}

function write(state) {
  try {
    sessionStorage.setItem(KEY, JSON.stringify({ selected: [...state.selected], known: [...state.known] }));
  } catch {
    /* ignore */
  }
}

/** Đồng bộ lựa chọn với các dòng hiện có trong giỏ: thêm dòng mới (chọn sẵn), bỏ dòng đã bị xóa. */
function reconcile(state, items) {
  const ids = items.map((i) => i.productId);
  const next = { selected: new Set(), known: new Set(ids) };
  ids.forEach((id) => {
    if (!state || !state.known.has(id) || state.selected.has(id)) next.selected.add(id);
  });
  return next;
}

/** Các dòng giỏ được thanh toán: đã chọn và còn đủ hàng. */
export function checkoutLines(items, state) {
  return (items || []).filter((i) => i.available && state.selected.has(i.productId));
}

export function summarize(lines) {
  return {
    items: lines,
    total: lines.reduce((s, i) => s + i.subtotal, 0),
    count: lines.reduce((s, i) => s + i.quantity, 0),
    productIds: lines.map((i) => i.productId),
  };
}

/** Sau khi đặt hàng: bỏ các sản phẩm đã mua khỏi lựa chọn (chúng cũng đã rời khỏi giỏ). */
export function forgetPurchased(productIds) {
  const state = read();
  if (!state) return;
  productIds.forEach((id) => {
    state.selected.delete(id);
    state.known.delete(id);
  });
  write(state);
}

export function useCartSelection(items) {
  // Giỏ chưa tải xong (items undefined) thì giữ nguyên lựa chọn đã lưu, không coi mọi dòng là "mới".
  const [state, setState] = useState(() => (items ? reconcile(read(), items) : read() || EMPTY));
  const key = items ? items.map((i) => i.productId).join(",") : null;

  useEffect(() => {
    if (key === null) return;
    setState((prev) => {
      const next = reconcile(prev === EMPTY ? read() : prev, items);
      write(next);
      return next;
    });
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [key]);

  const update = useCallback((fn) => {
    setState((prev) => {
      const next = { selected: new Set(prev.selected), known: new Set(prev.known) };
      fn(next.selected);
      write(next);
      return next;
    });
  }, []);

  const toggle = useCallback((id) => update((s) => (s.has(id) ? s.delete(id) : s.add(id))), [update]);
  const setAll = useCallback(
    (checked) => update((s) => (items || []).filter((i) => i.available).forEach((i) => (checked ? s.add(i.productId) : s.delete(i.productId)))),
    [update, items],
  );

  const checkout = useMemo(() => summarize(checkoutLines(items, state)), [items, state]);
  return { isSelected: (id) => state.selected.has(id), toggle, setAll, checkout };
}
