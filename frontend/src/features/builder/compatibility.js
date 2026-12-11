/**
 * Kiểm tra tương thích phía client để LỌC danh sách khi chọn linh kiện (BLD-01 selector, CUS-02 "Tương thích với build").
 * Kết quả chính thức vẫn lấy từ backend (BuildResponse.compatibility).
 * selected: { [category]: ProductResponse }
 * Trả về null nếu tương thích, hoặc chuỗi lý do nếu không.
 */
/**
 * Ước tính công suất, đồng bộ với rule PSU_POWER_BUDGET ở backend (seed 021):
 * cần (TDP CPU + TDP GPU + POWER_BASE_W) × POWER_MARGIN ≤ công suất nguồn.
 */
export const POWER_BASE_W = 100;
export const POWER_MARGIN = 1.2;

/** Công suất nguồn tối thiểu (W) cho mức tiêu thụ ước tính, làm tròn lên. */
export function requiredPsuWatts(drawW) {
  return Math.ceil(drawW * POWER_MARGIN);
}

export function incompatibilityReason(product, selected) {
  const s = product.specifications || {};
  const cpu = selected.CPU?.specifications;
  const mb = selected.MAINBOARD?.specifications;
  const ram = selected.RAM?.specifications;
  const gpu = selected.GPU?.specifications;
  const pcCase = selected.CASE?.specifications;
  const cooler = selected.COOLER?.specifications;

  switch (product.category) {
    case "CPU":
      if (mb && s.socket !== mb.socket) return `Khác socket mainboard (${mb.socket})`;
      if (cooler?.sockets && !cooler.sockets.includes(s.socket)) return `Tản nhiệt không hỗ trợ ${s.socket}`;
      break;
    case "MAINBOARD":
      if (cpu && s.socket !== cpu.socket) return `Không khớp socket CPU (${cpu.socket})`;
      if (ram && s.ramType !== ram.ramType) return `Không hỗ trợ ${ram.ramType}`;
      if (pcCase?.formFactors && !pcCase.formFactors.includes(s.formFactor)) return `Case không vừa ${s.formFactor}`;
      break;
    case "RAM":
      if (mb && s.ramType !== mb.ramType) return `Mainboard chỉ hỗ trợ ${mb.ramType}`;
      break;
    case "GPU":
      if (pcCase?.maxGpuLengthMm && s.lengthMm > pcCase.maxGpuLengthMm) return `Dài ${s.lengthMm}mm, case chỉ chứa ${pcCase.maxGpuLengthMm}mm`;
      break;
    case "PSU":
      if (gpu?.recommendedPsuW && s.wattage < gpu.recommendedPsuW) return `Thấp hơn ${gpu.recommendedPsuW}W khuyến nghị cho GPU`;
      if ((cpu?.tdpW || gpu?.tdpW) && s.wattage) {
        const need = requiredPsuWatts((cpu?.tdpW || 0) + (gpu?.tdpW || 0) + POWER_BASE_W);
        if (s.wattage < need) return `Cần khoảng ${need}W cho CPU + GPU đã chọn`;
      }
      break;
    case "CASE":
      if (mb && s.formFactors && !s.formFactors.includes(mb.formFactor)) return `Không hỗ trợ mainboard ${mb.formFactor}`;
      if (gpu && s.maxGpuLengthMm && gpu.lengthMm > s.maxGpuLengthMm) return `GPU dài ${gpu.lengthMm}mm vượt giới hạn`;
      break;
    case "COOLER":
      if (cpu && s.sockets && !s.sockets.includes(cpu.socket)) return `Không hỗ trợ socket ${cpu.socket}`;
      if (cpu && s.maxTdpW && cpu.tdpW > s.maxTdpW) return `Chỉ tản được ${s.maxTdpW}W`;
      if (pcCase?.maxCoolerHeightMm && s.heightMm > pcCase.maxCoolerHeightMm) return `Cao ${s.heightMm}mm, case chỉ chứa ${pcCase.maxCoolerHeightMm}mm`;
      break;
    default:
  }
  return null;
}

/** Ước lượng công suất tiêu thụ của build (W), chưa nhân hệ số an toàn. */
export function estimateWattage(selected) {
  const cpu = selected.CPU?.specifications?.tdpW || 0;
  const gpu = selected.GPU?.specifications?.tdpW || 0;
  return cpu + gpu + (Object.keys(selected).length ? POWER_BASE_W : 0);
}

/** Map BuildResponse.items -> {category: product đầy đủ} dựa trên danh sách sản phẩm đã tải. */
export function selectedFromBuild(build, products = []) {
  const map = {};
  (build?.items || []).forEach((item) => {
    const full = products.find((p) => p.id === item.productId);
    map[item.category] = full || { id: item.productId, name: item.name, price: item.price, category: item.category, specifications: {} };
  });
  return map;
}
