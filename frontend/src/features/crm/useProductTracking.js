import { useEffect, useRef, useState } from "react";
import { trackingApi } from "../../api/trackingApi";
import { trackingStore } from "./trackingStore";

/** Không tương tác quá lâu (giây) → coi như đã rời máy, đồng hồ dừng. */
const IDLE_AFTER = 60;
const ACTIVITY_EVENTS = ["scroll", "mousemove", "keydown", "touchstart", "click"];

/**
 * Tracking trang chi tiết sản phẩm.
 * - Mở trang → VIEWED.
 * - Đếm "thời gian xem thực": chỉ tăng khi tab đang hiện VÀ có tương tác trong 60s gần nhất.
 * - Đủ ngưỡng (45s, lấy từ backend) → ENGAGED + trả engaged=true để trang quyết định hiện popup.
 * Gửi event chỉ khi khách đã đồng ý tracking (trackingApi tự kiểm tra); đồng hồ vẫn chạy cục bộ để popup hoạt động.
 */
export function useProductTracking(productId) {
  const [engaged, setEngaged] = useState(false);
  const thresholdRef = useRef(45);

  // Lấy ngưỡng một lần.
  useEffect(() => {
    let alive = true;
    trackingApi.engagedAfterSeconds().then((s) => {
      if (alive) thresholdRef.current = s;
    });
    return () => {
      alive = false;
    };
  }, []);

  // VIEWED: khi mở sản phẩm, và khi khách vừa bấm "Đồng ý" trong lúc đang xem.
  useEffect(() => {
    if (!productId) return undefined;
    trackingApi.event(productId, "VIEWED");
    return trackingStore.subscribe((consent) => {
      if (consent === "accepted") trackingApi.event(productId, "VIEWED");
    });
  }, [productId]);

  // Đồng hồ thời gian xem thực; đặt lại khi chuyển sang sản phẩm khác.
  useEffect(() => {
    if (!productId) return undefined;
    setEngaged(false);
    let activeSeconds = 0;
    let lastActivity = Date.now();
    let done = false;

    const onActivity = () => {
      lastActivity = Date.now();
    };
    ACTIVITY_EVENTS.forEach((e) => window.addEventListener(e, onActivity, { passive: true }));

    const timer = setInterval(() => {
      if (done) return;
      const visible = document.visibilityState === "visible";
      const recentlyActive = Date.now() - lastActivity < IDLE_AFTER * 1000;
      if (!visible || !recentlyActive) return;
      activeSeconds += 1;
      if (activeSeconds >= thresholdRef.current) {
        done = true;
        trackingApi.event(productId, "ENGAGED", activeSeconds);
        setEngaged(true);
      }
    }, 1000);

    return () => {
      clearInterval(timer);
      ACTIVITY_EVENTS.forEach((e) => window.removeEventListener(e, onActivity));
    };
  }, [productId]);

  return { engaged };
}
