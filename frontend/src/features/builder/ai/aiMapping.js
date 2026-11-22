/**
 * Đổi constraints giữa FE (state của AiBuilderPage / GuidedForm, "owned" là nhãn tiếng Việt)
 * và backend /api/v1/ai ("owned" là mã category, budget trong 5–200 triệu).
 */
const OWNED_TO_CODE = { SSD: "STORAGE", Case: "CASE", Nguồn: "PSU" };
const CODE_TO_OWNED = {
  STORAGE: "SSD",
  CASE: "Case",
  PSU: "Nguồn",
  CPU: "CPU",
  MAINBOARD: "Mainboard",
  RAM: "RAM",
  GPU: "Card đồ họa",
  COOLER: "Tản nhiệt",
};
export const MIN_BUDGET = 5_000_000;
export const MAX_BUDGET = 200_000_000;

export function toApiConstraints(c) {
  return {
    budget: c.budget >= MIN_BUDGET && c.budget <= MAX_BUDGET ? c.budget : null,
    purpose: c.purpose || null,
    cpuBrand: c.cpuBrand || null,
    gpuBrand: c.gpuBrand || null,
    resolution: c.resolution || null,
    priorities: c.priorities || [],
    // "Màn hình", "Bàn phím/chuột" không phải linh kiện của build → không gửi
    owned: (c.owned || []).map((o) => OWNED_TO_CODE[o]).filter(Boolean),
  };
}

/** Ghép constraints backend trả về vào state FE; giữ những gì backend không quản (required, "Màn hình"...). */
export function fromApiConstraints(api, base) {
  if (!api) return base;
  const keptOwned = (base.owned || []).filter((o) => !OWNED_TO_CODE[o]);
  return {
    ...base,
    budget: api.budget ?? null,
    purpose: api.purpose ?? null,
    cpuBrand: api.cpuBrand ?? null,
    gpuBrand: api.gpuBrand ?? null,
    resolution: api.resolution ?? null,
    priorities: api.priorities ?? [],
    owned: [...new Set([...(api.owned || []).map((code) => CODE_TO_OWNED[code] || code), ...keptOwned])],
  };
}
