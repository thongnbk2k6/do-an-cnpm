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
