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
  MONITOR: { label: "Màn hình", short: "Màn hình", icon: "monitor", required: false },
  KEYBOARD: { label: "Bàn phím", short: "Bàn phím", icon: "keyboard", required: false },
  MOUSE: { label: "Chuột", short: "Chuột", icon: "mouse", required: false },
  HEADSET: { label: "Tai nghe", short: "Tai nghe", icon: "headphones", required: false },
};

/** Thứ tự slot trong PC Builder. */
export const BUILD_SLOTS = ["CPU", "MAINBOARD", "RAM", "GPU", "STORAGE", "PSU", "CASE", "COOLER"];

/** Các category gộp vào mục "Gear" trên menu (backend nhận nhiều category cách nhau bằng dấu phẩy). */
export const GEAR_CATEGORIES = ["KEYBOARD", "MOUSE", "HEADSET"];
export const GEAR_QUERY = GEAR_CATEGORIES.join(",");

/** Category có thể thêm vào PC Builder (gear và màn hình thì không). */
export const isBuildCategory = (code) => BUILD_SLOTS.includes(code);

/** Mục menu không ứng với đúng một category: nhóm Gear và PC lắp sẵn (combo). */
export const EXTRA_MENU = [
  { code: "GEAR", label: "Gear (phím, chuột, tai nghe)", short: "Gear", icon: "game", to: `/products?category=${GEAR_QUERY}` },
  { code: "PREBUILT", label: "PC lắp sẵn", short: "PC lắp sẵn", icon: "office", to: "/prebuilt" },
];

/** Combo.useCase (enum Purpose backend) -> nhãn. */
export const USE_CASE_LABEL = {
  OFFICE: "Văn phòng",
  DEV: "Học tập & Lập trình",
  GAMING: "Gaming",
  STREAMING: "Streaming",
  WORKSTATION: "Đồ họa",
  AI: "AI / Deep Learning",
};

/** OrderStatus enum backend -> nhãn + tone của Badge. */
export const ORDER_STATUS = {
  PENDING_PAYMENT: { label: "Chờ thanh toán", tone: "warning" },
  EXPIRED: { label: "Hết hạn thanh toán", tone: "warning" },
  CONFIRMED: { label: "Đã xác nhận", tone: "info" },
  PROCESSING: { label: "Đang chuẩn bị", tone: "info" },
  ON_HOLD: { label: "Tạm giữ", tone: "neutral" },
  CANCEL_REQUESTED: { label: "Chờ duyệt hủy", tone: "warning" },
  CANCELLED: { label: "Đã hủy", tone: "error" },
  REFUND_PENDING: { label: "Chờ hoàn tiền", tone: "warning" },
  REFUNDED: { label: "Đã hoàn tiền", tone: "info" },
  READY_TO_SHIP: { label: "Chờ lấy hàng", tone: "info" },
  SHIPPING: { label: "Đang giao", tone: "warning" },
  DELIVERY_FAILED: { label: "Giao thất bại", tone: "error" },
  DELIVERED: { label: "Đã giao", tone: "success" },
  COMPLETED: { label: "Hoàn thành", tone: "success" },
  RETURNED: { label: "Đã hoàn hàng", tone: "neutral" },
};

/** Shipment.Status backend -> nhãn. */
export const SHIPMENT_STATUS = {
  PENDING: "Chờ lấy hàng",
  IN_TRANSIT: "Đang vận chuyển",
  DELIVERY_FAILED: "Giao thất bại",
  DELIVERED: "Đã giao",
  RETURNED: "Đã hoàn về kho",
};

/** Đơn vị vận chuyển gợi ý khi tạo vận đơn (nhân viên vẫn có thể nhập tên khác). */
export const CARRIERS = ["GHN", "GHTK", "Viettel Post", "J&T Express"];

/** Hạn tự hoàn tất đơn đã giao, khớp app.orders.auto-complete-after mặc định của backend. */
export const AUTO_COMPLETE_DAYS = 7;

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
