package vn.edu.hcmut.smartpc.modules.pcbuilder.fixtures;

import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.ProductCategory;
import java.time.Instant;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Sản phẩm giả lập dùng trong test, không phải thông số từ nhà sản xuất.
 */
public final class ProductFixtures {

    public record ProductSnapshot(
            UUID id,
            ProductCategory category,
            String name,
            long unitPriceVnd,
            boolean active,
            Map<String, String> specs,
            Map<String, SpecProvenance> specProvenance) {

        public ProductSnapshot {
            specs = Map.copyOf(specs);
            specProvenance = Map.copyOf(specProvenance);
        }
    }

    public record SpecProvenance(
            String manufacturerMetric,
            String manufacturerValue,
            String sourceUrl,
            Instant verifiedAt) {}

    static final String CPU_POWER_KEY = "cpu_max_sustained_power_w";
    static final SpecProvenance FIXTURE_PROVENANCE = new SpecProvenance(
            "PPT", "142 W", "https://example.test/fixture-source", Instant.parse("2026-10-01T00:00:00Z"));

    public record ProductFixture(UUID id, ProductCategory category, String name, long priceVnd,
            boolean active, Map<String, String> specs) {

        public ProductSnapshot toSnapshot() {
            Map<String, SpecProvenance> provenance = specs.containsKey(CPU_POWER_KEY)
                    ? Map.of(CPU_POWER_KEY, FIXTURE_PROVENANCE)
                    : Map.of();
            return new ProductSnapshot(id, category, name, priceVnd, active, specs, provenance);
        }
    }

    // Bộ xử lý
    public static final ProductFixture CPU_AM5_7700 = product(101, ProductCategory.CPU, "Ryzen 7 7700", 8_990_000L, true,
            "socket", "AM5", "tdp_w", "105", CPU_POWER_KEY, "142", "integrated_gpu", "true", "cooler_included", "false");
    public static final ProductFixture CPU_LGA1700_14600K = product(102, ProductCategory.CPU, "Core i5-14600K", 7_990_000L, true,
            "socket", "LGA1700", "tdp_w", "125", CPU_POWER_KEY, "181", "integrated_gpu", "true", "cooler_included", "false");
    public static final ProductFixture CPU_AM5_NO_POWER_DATA = product(103, ProductCategory.CPU,
            "Ryzen 5 7600 (thiếu công suất chuẩn hóa)", 5_490_000L, true,
            "socket", "AM5", "tdp_w", "65", "integrated_gpu", "true", "cooler_included", "false");
    public static final ProductFixture CPU_LGA1700_DISCONTINUED = product(104, ProductCategory.CPU,
            "Core i3-12100 (ngừng bán)", 2_790_000L, false,
            "socket", "LGA1700", "tdp_w", "60", CPU_POWER_KEY, "89", "integrated_gpu", "true", "cooler_included", "true");

    // Bo mạch chủ
    public static final ProductFixture MB_AM5_B650 = product(201, ProductCategory.MOTHERBOARD, "B650 ATX", 4_490_000L, true,
            "socket", "AM5", "memory_type", "DDR5", "form_factor", "ATX", "memory_slots", "4",
            "max_memory_gb", "128", "nvme_m2_slots", "2", "sata_ports", "4");
    public static final ProductFixture MB_LGA1700_B760 = product(202, ProductCategory.MOTHERBOARD, "B760 mATX DDR4", 3_290_000L, true,
            "socket", "LGA1700", "memory_type", "DDR4", "form_factor", "MATX", "memory_slots", "4",
            "max_memory_gb", "128", "nvme_m2_slots", "1", "sata_ports", "4");

    // Bộ nhớ
    public static final ProductFixture MEM_DDR5_32 = product(301, ProductCategory.MEMORY, "DDR5 2x16GB 6000MHz", 2_090_000L, true,
            "memory_type", "DDR5", "modules", "2", "capacity_gb", "32");
    public static final ProductFixture MEM_DDR4_16 = product(302, ProductCategory.MEMORY, "DDR4 2x8GB 3200MHz", 890_000L, true,
            "memory_type", "DDR4", "modules", "2", "capacity_gb", "16");

    // Card đồ họa
    public static final ProductFixture GPU_RTX4070S = product(401, ProductCategory.GPU, "RTX 4070 Super", 15_490_000L, true,
            "length_mm", "285", "gpu_board_power_w", "220");
    public static final ProductFixture GPU_RX7600 = product(402, ProductCategory.GPU, "RX 7600", 6_990_000L, true,
            "length_mm", "240", "gpu_board_power_w", "165");

    // Thiết bị lưu trữ
    public static final ProductFixture STO_NVME_1TB = product(501, ProductCategory.STORAGE, "NVMe M.2 PCIe 1TB", 2_190_000L, true,
            "form_factor", "M2", "interface", "PCIe", "protocol", "NVMe");
    public static final ProductFixture STO_SATA_2_5_500 = product(502, ProductCategory.STORAGE, "SATA 2.5 SSD 500GB", 1_090_000L, true,
            "form_factor", "2_5", "interface", "SATA");
    public static final ProductFixture STO_HDD_3_5_2TB = product(503, ProductCategory.STORAGE, "HDD 3.5 2TB", 1_490_000L, true,
            "form_factor", "3_5", "interface", "SATA");
    /** Tổ hợp không được hỗ trợ ở MVP. Chỉ dùng làm ca lỗi, không seed như cấu hình hợp lệ. */
    public static final ProductFixture STO_M2_SATA_UNSUPPORTED = product(504, ProductCategory.STORAGE,
            "M.2 SATA (không hỗ trợ MVP, chỉ dùng test)", 1_290_000L, true,
            "form_factor", "M2", "interface", "SATA");

    // Nguồn
    public static final ProductFixture PSU_750_ATX = product(601, ProductCategory.PSU, "750W ATX", 2_490_000L, true,
            "wattage_w", "750", "form_factor", "ATX");
    public static final ProductFixture PSU_550_SFX = product(602, ProductCategory.PSU, "550W SFX", 2_290_000L, true,
            "wattage_w", "550", "form_factor", "SFX");
    public static final ProductFixture PSU_450_ATX = product(603, ProductCategory.PSU,
            "450W ATX (dùng test quá tải)", 890_000L, true, "wattage_w", "450", "form_factor", "ATX");

    // Vỏ máy
    public static final ProductFixture CASE_MID_ATX = product(701, ProductCategory.CASE, "Mid tower ATX", 1_790_000L, true,
            "max_motherboard_form_factor", "ATX", "max_gpu_length_mm", "330", "max_cooler_height_mm", "165",
            "psu_form_factor", "ATX_OR_SFX");
    public static final ProductFixture CASE_COMPACT_ATX = product(702, ProductCategory.CASE,
            "Compact ATX (GPU tối đa 260 mm)", 1_190_000L, true,
            "max_motherboard_form_factor", "ATX", "max_gpu_length_mm", "260", "max_cooler_height_mm", "165",
            "psu_form_factor", "ATX");

    // Tản nhiệt
    public static final ProductFixture COOLER_TOWER_6 = product(801, ProductCategory.COOLER, "Tháp tản 6 ống đồng", 890_000L, true,
            "supported_sockets", "AM4,AM5,LGA1700", "height_mm", "158", "max_tdp_w", "220");
    public static final ProductFixture COOLER_LOW_PROFILE = product(802, ProductCategory.COOLER, "Tản thấp 120 mm", 390_000L, true,
            "supported_sockets", "LGA1700,AM5", "height_mm", "120", "max_tdp_w", "150");

    private ProductFixtures() {}

    public static List<ProductFixture> all() {
        return List.of(
                CPU_AM5_7700, CPU_LGA1700_14600K, CPU_AM5_NO_POWER_DATA, CPU_LGA1700_DISCONTINUED,
                MB_AM5_B650, MB_LGA1700_B760,
                MEM_DDR5_32, MEM_DDR4_16,
                GPU_RTX4070S, GPU_RX7600,
                STO_NVME_1TB, STO_SATA_2_5_500, STO_HDD_3_5_2TB, STO_M2_SATA_UNSUPPORTED,
                PSU_750_ATX, PSU_550_SFX, PSU_450_ATX,
                CASE_MID_ATX, CASE_COMPACT_ATX,
                COOLER_TOWER_6, COOLER_LOW_PROFILE);
    }

    private static ProductFixture product(long n, ProductCategory category, String name, long priceVnd,
            boolean active, String... keyValues) {
        return new ProductFixture(new UUID(0L, n), category, name, priceVnd, active, specs(keyValues));
    }

    private static Map<String, String> specs(String... keyValues) {
        if (keyValues.length % 2 != 0) {
            throw new IllegalArgumentException("Cặp khóa/giá trị không cân");
        }
        Map<String, String> map = new LinkedHashMap<>();
        for (int i = 0; i < keyValues.length; i += 2) {
            map.put(keyValues[i], keyValues[i + 1]);
        }
        return Collections.unmodifiableMap(map);
    }
}
