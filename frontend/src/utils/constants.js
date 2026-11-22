/** Metadata cho category code của backend (categories.code). */
export const CATEGORY_META = {
  CPU: { label: "CPU – Bộ vi xử lý", short: "CPU", icon: "cpu", required: true },
  MAINBOARD: { label: "Mainboard", short: "Mainboard", icon: "motherboard", required: true },
  RAM: { label: "RAM", short: "RAM", icon: "ram", required: true },
  GPU: { label: "VGA – Card màn hình", short: "VGA", icon: "gpu", required: false },
  STORAGE: { label: "Ổ cứng SSD / HDD", short: "Ổ cứng", icon: "ssd", required: true },
  PSU: { label: "Nguồn máy tính", short: "Nguồn", icon: "psu", required: true },
  CASE: { label: "Vỏ case", short: "Vỏ case", icon: "case", required: true },
  COOLER: { label: "Tản nhiệt", short: "Tản nhiệt", icon: "fan", required: false },
};

/** Thứ tự slot trong PC Builder. */
export const BUILD_SLOTS = ["CPU", "MAINBOARD", "RAM", "GPU", "STORAGE", "PSU", "CASE", "COOLER"];

/** Danh mục ngoài catalog chính (hiển thị menu như Figma, chưa có dữ liệu). */
export const EXTRA_MENU = [
  { code: "MONITOR", label: "Màn hình", icon: "monitor" },
  { code: "GEAR", label: "Gear (phím, chuột, tai nghe)", icon: "game" },
  { code: "PREBUILT", label: "PC lắp sẵn", icon: "office" },
];

/** OrderStatus enum backend -> nhãn + tone của Badge. */
export const ORDER_STATUS = {
  PENDING_PAYMENT: { label: "Chờ thanh toán", tone: "warning" },
  EXPIRED: { label: "Hết hạn thanh toán", tone: "warning" },
  CONFIRMED: { label: "Đã xác nhận", tone: "info" },
  PROCESSING: { label: "Đang giao", tone: "warning" },
  ON_HOLD: { label: "Tạm giữ", tone: "neutral" },
  CANCEL_REQUESTED: { label: "Chờ duyệt hủy", tone: "warning" },
  CANCELLED: { label: "Đã hủy", tone: "error" },
  REFUND_PENDING: { label: "Chờ hoàn tiền", tone: "warning" },
  REFUNDED: { label: "Đã hoàn tiền", tone: "info" },
  DELIVERED: { label: "Đã giao", tone: "success" },
};

export const ROLE_LABEL = { CUSTOMER: "Khách hàng", STAFF: "Nhân viên", OWNER: "Chủ cửa hàng" };

export const SORT_OPTIONS = [
  { value: "name,asc", label: "Tên A → Z" },
  { value: "price,asc", label: "Giá tăng dần" },
  { value: "price,desc", label: "Giá giảm dần" },
];

export const PRICE_RANGES = [
  { value: "0-5000000", label: "Dưới 5 triệu", min: 0, max: 5000000 },
  { value: "5000000-10000000", label: "5 – 10 triệu", min: 5000000, max: 10000000 },
  { value: "10000000-20000000", label: "10 – 20 triệu", min: 10000000, max: 20000000 },
  { value: "20000000-", label: "Trên 20 triệu", min: 20000000 },
];
