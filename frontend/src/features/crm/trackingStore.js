/**
 * CRM tracking – dữ liệu lưu trong trình duyệt.
 * - consent:  localStorage   "accepted" | "declined" | null (chưa chọn)
 * - anonId:   localStorage   UUID ngẫu nhiên, CHỈ tồn tại khi khách đồng ý (gửi qua header X-Anonymous-Id)
 * - popup:    sessionStorage đã hiện popup trong phiên này chưa (đóng tab là reset → "1 lần mỗi phiên")
 */
const CONSENT_KEY = "smartpc-consent";
const ANON_KEY = "smartpc-anon-id";
const POPUP_KEY = "smartpc-engage-popup";

const listeners = new Set();

function safeGet(storage, key) {
  try {
    return storage.getItem(key);
  } catch {
    return null;
  }
}
function safeSet(storage, key, value) {
  try {
    if (value === null) storage.removeItem(key);
    else storage.setItem(key, value);
  } catch {
    /* trình duyệt chặn storage (chế độ riêng tư...) → coi như không lưu được */
  }
}

function newId() {
  if (typeof crypto !== "undefined" && crypto.randomUUID) return crypto.randomUUID();
  // Trình duyệt cũ / http không bảo mật: tự tạo chuỗi ngẫu nhiên đủ dài, đúng định dạng backend chấp nhận.
  return `${Date.now().toString(16)}-${Math.random().toString(16).slice(2)}-${Math.random().toString(16).slice(2)}`;
}

export const trackingStore = {
  /** "accepted" | "declined" | null */
  getConsent: () => safeGet(localStorage, CONSENT_KEY),

  /** id hiện tại hoặc null nếu khách chưa đồng ý */
  getAnonymousId() {
    if (this.getConsent() !== "accepted") return null;
    return safeGet(localStorage, ANON_KEY);
  },

  accept() {
    safeSet(localStorage, CONSENT_KEY, "accepted");
    if (!safeGet(localStorage, ANON_KEY)) safeSet(localStorage, ANON_KEY, newId());
    listeners.forEach((fn) => fn("accepted"));
  },

  decline() {
    safeSet(localStorage, CONSENT_KEY, "declined");
    safeSet(localStorage, ANON_KEY, null);   // từ chối thì xoá luôn id cũ
    listeners.forEach((fn) => fn("declined"));
  },

  wasPopupShown: () => safeGet(sessionStorage, POPUP_KEY) === "1",
  markPopupShown: () => safeSet(sessionStorage, POPUP_KEY, "1"),

  /** Đăng ký nghe thay đổi consent; trả về hàm huỷ. */
  subscribe(fn) {
    listeners.add(fn);
    return () => listeners.delete(fn);
  },
};
