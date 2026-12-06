import { useCallback, useEffect, useRef, useState } from "react";
import { useQuery, useQueryClient } from "@tanstack/react-query";
import { flashSaleApi } from "../../../api/flashSaleApi";

export const FLASH_SALE_KEY = ["flash-sale", "current"];

/**
 * Chiến dịch flash sale đang diễn ra (null nếu không có). Cả header, trang chủ, thẻ sản phẩm dùng chung
 * một query nên chỉ gọi API một lần. Tải lại mỗi phút để bắt chiến dịch mới bắt đầu.
 */
export function useCurrentFlashSale() {
  return useQuery({
    queryKey: FLASH_SALE_KEY,
    queryFn: flashSaleApi.current,
    staleTime: 30 * 1000,
    refetchInterval: 60 * 1000,
  });
}

/**
 * Khi chiến dịch hết giờ: tải lại mọi dữ liệu có giá để giá và giao diện về bình thường ngay,
 * không chờ lần tải lại kế tiếp.
 */
export function useRefreshPricesWhenSaleEnds() {
  const qc = useQueryClient();
  return useCallback(() => {
    ["flash-sale", "products", "product", "cart", "build", "builds", "combos"].forEach((key) => qc.invalidateQueries({ queryKey: [key] }));
  }, [qc]);
}

/** Số giây còn lại tới `endsAt`, cập nhật mỗi giây; gọi onEnd một lần khi về 0. */
export function useCountdown(endsAt, onEnd) {
  const target = endsAt ? new Date(endsAt).getTime() : null;
  const calc = useCallback(() => (target ? Math.max(0, Math.floor((target - Date.now()) / 1000)) : 0), [target]);
  const [left, setLeft] = useState(calc);
  const ended = useRef(false);
  const onEndRef = useRef(onEnd);
  onEndRef.current = onEnd;

  useEffect(() => {
    ended.current = false;
    setLeft(calc());
    if (!target) return undefined;
    const t = setInterval(() => {
      const next = calc();
      setLeft(next);
      if (next === 0 && !ended.current) {
        ended.current = true;
        clearInterval(t);
        onEndRef.current?.();
      }
    }, 1000);
    return () => clearInterval(t);
  }, [target, calc]);
  return left;
}

/** 93784 giây -> {days: 1, parts: ["02", "03", "04"]} */
export function splitDuration(seconds) {
  const days = Math.floor(seconds / 86400);
  const rest = seconds % 86400;
  const parts = [Math.floor(rest / 3600), Math.floor((rest % 3600) / 60), rest % 60].map((n) => String(n).padStart(2, "0"));
  return { days, parts };
}
