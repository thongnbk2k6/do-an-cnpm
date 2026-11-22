/** Bộ lọc theo spec cho từng category (Figma CUS-02: "Bộ lọc thay đổi theo category, lấy từ Attribute schema (ADM-13)"). */
export const SPEC_FILTERS = {
  CPU: [
    { key: "socket", label: "Socket" },
    {
      key: "cores",
      label: "Số nhân",
      buckets: [
        { value: "6", label: "6 nhân", test: (v) => v === 6 },
        { value: "8", label: "8 nhân", test: (v) => v === 8 },
        { value: "10+", label: "10+ nhân", test: (v) => v >= 10 },
      ],
    },
    {
      key: "tdpW",
      label: "TDP",
      buckets: [
        { value: "le65", label: "≤ 65W", test: (v) => v <= 65 },
        { value: "66-125", label: "66–125W", test: (v) => v > 65 && v <= 125 },
        { value: "gt125", label: "> 125W", test: (v) => v > 125 },
      ],
    },
  ],
  MAINBOARD: [{ key: "socket", label: "Socket" }, { key: "ramType", label: "Loại RAM" }, { key: "formFactor", label: "Kích thước" }],
  RAM: [{ key: "ramType", label: "Loại RAM" }, { key: "capacityGB", label: "Dung lượng (GB)" }],
  GPU: [{ key: "chipset", label: "Chipset" }, { key: "vramGB", label: "VRAM (GB)" }],
  STORAGE: [{ key: "type", label: "Loại" }, { key: "capacityGB", label: "Dung lượng (GB)" }],
  PSU: [{ key: "wattage", label: "Công suất (W)" }, { key: "efficiency", label: "Chuẩn hiệu suất" }],
  CASE: [{ key: "type", label: "Loại case" }],
  COOLER: [{ key: "type", label: "Loại tản" }],
  MONITOR: [
    { key: "sizeInch", label: "Kích thước (inch)" },
    { key: "resolution", label: "Độ phân giải" },
    { key: "refreshHz", label: "Tần số quét (Hz)" },
    { key: "panel", label: "Tấm nền" },
  ],
  KEYBOARD: [{ key: "layout", label: "Layout" }, { key: "connection", label: "Kết nối" }],
  MOUSE: [{ key: "connection", label: "Kết nối" }],
  HEADSET: [{ key: "connection", label: "Kết nối" }, { key: "surround", label: "Âm thanh" }],
};

/** Tạo danh sách option {value,label,count} cho 1 filter từ dữ liệu sản phẩm. */
export function buildOptions(filter, products) {
  if (filter.buckets) {
    return filter.buckets
      .map((b) => ({ value: b.value, label: b.label, count: products.filter((p) => b.test(p.specifications?.[filter.key])).length }))
      .filter((o) => o.count > 0);
  }
  const counts = {};
  products.forEach((p) => {
    const v = p.specifications?.[filter.key];
    if (v === undefined || v === null) return;
    counts[v] = (counts[v] || 0) + 1;
  });
  return Object.entries(counts)
    .sort(([a], [b]) => String(a).localeCompare(String(b), "vi", { numeric: true }))
    .map(([value, count]) => ({ value, label: value, count }));
}

export function matchesSpec(product, filter, values) {
  if (!values?.length) return true;
  const v = product.specifications?.[filter.key];
  if (filter.buckets) return filter.buckets.some((b) => values.includes(b.value) && b.test(v));
  return values.includes(String(v));
}
