import { http, USE_MOCK } from "./httpClient";
import { trackingStore } from "../features/crm/trackingStore";

/** Ngưỡng mặc định khi chưa lấy được config (khớp app.tracking.engaged-after ở backend). */
const DEFAULT_ENGAGED_AFTER = 45;

/**
 * TrackingController — /api/v1/tracking.
 * Mọi hàm "bắn rồi quên": không bao giờ ném lỗi, tracking hỏng không được làm hỏng trang.
 * Chế độ mock không có backend → không gọi gì.
 */
export const trackingApi = {
  /** -> số giây xem thực trước khi ghi ENGAGED / hiện popup */
  async engagedAfterSeconds() {
    if (USE_MOCK) return DEFAULT_ENGAGED_AFTER;
    try {
      const data = await http.get("/tracking/config", { auth: false });
      return data?.engagedAfterSeconds || DEFAULT_ENGAGED_AFTER;
    } catch {
      return DEFAULT_ENGAGED_AFTER;
    }
  },

  /** type: "VIEWED" | "ENGAGED". Không gửi nếu khách chưa đồng ý tracking. */
  event(productId, type, dwellSeconds) {
    if (USE_MOCK || !productId || !trackingStore.getAnonymousId()) return;
    http.post("/tracking/events", { productId, type, dwellSeconds }).catch(() => {});
  },

  /** Gọi sau khi khách đăng nhập: gắn lịch sử ẩn danh vào tài khoản. */
  identify() {
    if (USE_MOCK || !trackingStore.getAnonymousId()) return;
    http.post("/tracking/identify").catch(() => {});
  },
};
