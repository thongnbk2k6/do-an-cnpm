/** Giai đoạn vòng đời khách: nhãn, màu badge, giải thích (khớp LifecycleStage ở backend). */
export const STAGES = [
  { value: "LEAD", label: "Lead", badge: "neutral", hint: "Có tài khoản, chưa mua" },
  { value: "ENGAGED", label: "Lead nóng", badge: "warning", hint: "Chưa mua, quan tâm nhiều" },
  { value: "CUSTOMER", label: "Khách hàng", badge: "info", hint: "Đã mua 1 đơn" },
  { value: "REPEAT", label: "Khách quen", badge: "success", hint: "Đã mua từ 2 đơn" },
  { value: "AT_RISK", label: "Có nguy cơ rời bỏ", badge: "error", hint: "90 ngày không hoạt động" },
];
export const STAGE_BY_VALUE = Object.fromEntries(STAGES.map((s) => [s.value, s]));

/** Loại hành vi tracking. */
export const EVENT_LABEL = {
  VIEWED: "Xem sản phẩm",
  ENGAGED: "Xem kỹ",
  ADD_TO_CART: "Thêm vào giỏ",
  ADD_TO_BUILD: "Thêm vào cấu hình PC",
  WATCH: "Theo dõi sản phẩm",
};
export const EVENT_ICON = { VIEWED: "eye", ENGAGED: "eye", ADD_TO_CART: "cart", ADD_TO_BUILD: "cpu", WATCH: "bell" };

/** "19.00" -> "19"; "8.10" -> "8,1" */
export const formatScore = (n) => Number(n || 0).toLocaleString("vi-VN", { maximumFractionDigits: 1 });

/** Chiến dịch email gợi ý (giai đoạn 5): trigger và lý do bị chặn (khớp backend). */
export const CAMPAIGN_TRIGGER = {
  PRICE_DROP_INTEREST: { label: "Sản phẩm quan tâm giảm giá", badge: "success", icon: "bolt" },
  ABANDONED_CART: { label: "Giỏ hàng bỏ quên", badge: "warning", icon: "cart" },
  ENGAGED_DIGEST: { label: "Gợi ý cho lead nóng", badge: "info", icon: "sparkle" },
};
export const SUPPRESS_REASON = {
  NOT_OPTED_IN: "Chưa đồng ý nhận email",
  FREQUENCY_CAP: "Đã nhận đủ email gợi ý (1 / 48 giờ, 2 / tuần)",
  NO_PRODUCTS: "Sản phẩm đã mua / hết hàng / ngừng bán",
  ALREADY_SENT: "Đã nhận email này rồi",
};
export const EMAIL_STATUS = {
  PENDING: { label: "Đang chờ gửi", badge: "warning" },
  SENT: { label: "Đã gửi", badge: "success" },
  FAILED: { label: "Gửi lỗi", badge: "error" },
  SUPPRESSED: { label: "Bị chặn", badge: "neutral" },
};
