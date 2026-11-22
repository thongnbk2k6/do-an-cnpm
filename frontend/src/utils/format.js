/** 8490000 -> "8.490.000đ" (format giá theo Figma) */
export function formatVnd(value) {
  const n = Number(value);
  if (!Number.isFinite(n)) return "—";
  return `${Math.round(n).toLocaleString("vi-VN")}đ`;
}

/** ISO -> "09/11/2026 14:30" */
export function formatDateTime(iso) {
  if (!iso) return "—";
  const d = new Date(iso);
  return d.toLocaleString("vi-VN", { day: "2-digit", month: "2-digit", year: "numeric", hour: "2-digit", minute: "2-digit" });
}

export function formatDate(iso) {
  if (!iso) return "—";
  return new Date(iso).toLocaleDateString("vi-VN", { day: "2-digit", month: "2-digit", year: "numeric" });
}

/** Mã đơn ngắn để hiển thị khi backend chưa trả `code`. */
export function orderCode(order) {
  return order?.code || `#${String(order?.orderId || "").slice(0, 8).toUpperCase()}`;
}

/** Map specifications -> "AM5 · 65W · DDR5" */
export function specSummary(product) {
  const s = product?.specifications || {};
  const parts = {
    CPU: [s.socket, s.cores && `${s.cores}C/${s.threads}T`, s.tdpW && `${s.tdpW}W`],
    MAINBOARD: [s.socket, s.chipset, s.ramType, s.formFactor],
    RAM: [s.ramType, s.capacityGB && `${s.capacityGB}GB`, s.speedMHz && `${s.speedMHz}MHz`],
    GPU: [s.chipset, s.vramGB && `${s.vramGB}GB`, s.tdpW && `${s.tdpW}W`],
    STORAGE: [s.type || s.interface, s.capacityGB && `${s.capacityGB}GB`],
    PSU: [s.wattage && `${s.wattage}W`, s.efficiency],
    CASE: [Array.isArray(s.formFactors) ? s.formFactors.join("/") : s.formFactors, s.maxGpuLengthMm && `GPU ≤ ${s.maxGpuLengthMm}mm`],
    COOLER: [s.type, s.heightMm && `${s.heightMm}mm`, s.maxTdpW && `≤ ${s.maxTdpW}W`],
    MONITOR: [s.sizeInch && `${s.sizeInch}"`, s.resolution, s.refreshHz && `${s.refreshHz}Hz`, s.panel],
    KEYBOARD: [s.layout, s.switchType, s.connection],
    MOUSE: [s.dpi && `${s.dpi} DPI`, s.weightG && `${s.weightG}g`, s.connection],
    HEADSET: [s.connection, s.surround, s.microphone && "Có mic"],
  }[product?.category];
  const list = (parts || Object.values(s).slice(0, 3)).filter((v) => v !== undefined && v !== null && v !== false && v !== "");
  return list.join(" · ");
}

/** Tên hiển thị của key specifications. */
export const SPEC_LABELS = {
  socket: "Socket",
  cores: "Số nhân",
  threads: "Số luồng",
  baseClockGHz: "Xung cơ bản (GHz)",
  boostClockGHz: "Xung boost (GHz)",
  tdpW: "TDP (W)",
  integratedGraphics: "Đồ hoạ tích hợp",
  chipset: "Chipset",
  ramType: "Loại RAM",
  ramSlots: "Số khe RAM",
  maxRamGB: "RAM tối đa (GB)",
  formFactor: "Kích thước",
  formFactors: "Hỗ trợ mainboard",
  m2Slots: "Khe M.2",
  capacityGB: "Dung lượng (GB)",
  speedMHz: "Bus (MHz)",
  modules: "Số thanh",
  vramGB: "VRAM (GB)",
  lengthMm: "Chiều dài (mm)",
  recommendedPsuW: "Nguồn khuyến nghị (W)",
  wattage: "Công suất (W)",
  efficiency: "Chuẩn hiệu suất",
  modular: "Kiểu dây",
  maxGpuLengthMm: "GPU dài tối đa (mm)",
  maxCoolerHeightMm: "Tản cao tối đa (mm)",
  sockets: "Socket hỗ trợ",
  heightMm: "Chiều cao (mm)",
  maxTdpW: "TDP tối đa (W)",
  type: "Loại",
  interface: "Giao tiếp",
  readMBps: "Đọc (MB/s)",
  writeMBps: "Ghi (MB/s)",
  rpm: "Tốc độ quay (rpm)",
  casLatency: "CAS Latency",
  radiatorMm: "Kích thước rad (mm)",
  sizeInch: "Kích thước (inch)",
  resolution: "Độ phân giải",
  refreshHz: "Tần số quét (Hz)",
  panel: "Tấm nền",
  responseMs: "Phản hồi (ms)",
  layout: "Layout",
  switchType: "Switch",
  connection: "Kết nối",
  rgb: "LED RGB",
  dpi: "DPI",
  weightG: "Trọng lượng (g)",
  sensor: "Cảm biến",
  driverMm: "Driver (mm)",
  microphone: "Micro",
  surround: "Âm thanh",
};

export function formatSpecValue(value) {
  if (typeof value === "boolean") return value ? "Có" : "Không";
  if (Array.isArray(value)) return value.join(", ");
  return String(value);
}
