/**
 * Trích yêu cầu từ câu mô tả tự nhiên (heuristic phía client để hiển thị bảng "Yêu cầu đã hiểu").
 * Khi backend có AI endpoint, có thể chuyển việc này lên server.
 */
export const PURPOSES = {
  GAMING: "Gaming",
  WORKSTATION: "Đồ họa / Render",
  OFFICE: "Văn phòng / Học tập",
  DEV: "Lập trình",
  STREAMING: "Streaming / Edit video",
  AI: "AI / Machine learning",
};

export const EMPTY_CONSTRAINTS = {
  budget: null,
  purpose: null,
  resolution: null,
  priorities: [],
  cpuBrand: null,
  gpuBrand: null,
  owned: [],
  required: [],
};

export function parsePrompt(text, base = EMPTY_CONSTRAINTS) {
  const t = text.toLowerCase();
  const c = { ...base, priorities: [...base.priorities], owned: [...base.owned], required: [...base.required] };

  const money = t.match(/(\d+(?:[.,]\d+)?)\s*(triệu|tr|m\b)/);
  if (money) c.budget = Math.round(parseFloat(money[1].replace(",", ".")) * 1_000_000);
  const raw = t.match(/(\d{7,9})/);
  if (!money && raw) c.budget = Number(raw[1]);

  if (/game|gaming|chơi/.test(t)) c.purpose = "GAMING";
  else if (/đồ họa|đồ hoạ|render|3d|blender/.test(t)) c.purpose = "WORKSTATION";
  else if (/văn phòng|học|office/.test(t)) c.purpose = "OFFICE";
  else if (/lập trình|code|dev/.test(t)) c.purpose = "DEV";
  else if (/stream|edit video|dựng phim/.test(t)) c.purpose = "STREAMING";
  else if (/\bai\b|machine learning|deep learning/.test(t)) c.purpose = "AI";

  const res = t.match(/(1080p|1440p|2k|4k)/);
  if (res) c.resolution = res[1] === "2k" ? "1440p" : res[1];

  if (/amd|ryzen/.test(t)) c.cpuBrand = "AMD";
  if (/intel|core i\d/.test(t)) c.cpuBrand = "Intel";
  if (/nvidia|rtx|geforce/.test(t)) c.gpuBrand = "NVIDIA";
  if (/radeon|\brx\b/.test(t)) c.gpuBrand = "AMD";

  const add = (list, v) => !list.includes(v) && list.push(v);
  if (/êm|yên tĩnh|ồn/.test(t)) add(c.priorities, "Chạy êm");
  if (/nhỏ gọn|mini|itx/.test(t)) add(c.priorities, "Nhỏ gọn");
  if (/rgb|led/.test(t)) add(c.priorities, "RGB");
  if (/nâng cấp/.test(t)) add(c.priorities, "Dễ nâng cấp");
  if (/wifi/.test(t)) add(c.required, "WiFi");
  if (/đã có (màn|màn hình)/.test(t)) add(c.owned, "Màn hình");
  if (/đã có ssd/.test(t)) add(c.owned, "SSD");
  if (/đã có case/.test(t)) add(c.owned, "Case");
  if (/chưa có gì/.test(t)) c.owned = [];

  return c;
}

/** Thông tin còn thiếu bắt buộc phải hỏi lại trước khi tạo build. */
export function missingInfo(c) {
  const m = [];
  if (!c.budget) m.push("ngân sách");
  if (!c.purpose) m.push("mục đích sử dụng");
  return m;
}

export function constraintRows(c) {
  return [
    { key: "budget", label: "Ngân sách", value: c.budget ? `${c.budget.toLocaleString("vi-VN")}đ (±5%)` : "—" },
    { key: "purpose", label: "Mục đích", value: c.purpose ? `${PURPOSES[c.purpose]}${c.resolution ? ` ${c.resolution}` : ""}` : "—" },
    { key: "priorities", label: "Ưu tiên", value: c.priorities.join(", ") || "—" },
    { key: "cpuBrand", label: "Hãng ưa thích", value: [c.cpuBrand, c.gpuBrand && `GPU ${c.gpuBrand}`].filter(Boolean).join(" · ") || "Không" },
    { key: "owned", label: "Linh kiện đã có", value: c.owned.join(", ") || "Không" },
    { key: "required", label: "Bắt buộc", value: c.required.length ? `Có ${c.required.join(", ")}` : "Không" },
  ];
}

export function describe(c) {
  return [c.purpose && PURPOSES[c.purpose], c.resolution, c.budget && `khoảng ${Math.round(c.budget / 1_000_000)} triệu`, c.priorities.length && `ưu tiên ${c.priorities.join(", ").toLowerCase()}`, c.cpuBrand && `thích ${c.cpuBrand}`]
    .filter(Boolean)
    .join(", ");
}
