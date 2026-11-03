package vn.edu.hcmut.smartpc.modules.pcbuilder.fixtures;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Sản phẩm giả lập dùng trong test PC Builder. */
public final class ProductFixtures {

    public record ProductFixture(
            UUID id,
            String categoryCode,
            String name,
            long priceVnd,
            boolean active,
            Map<String, String> specs) {

        public ProductFixture {
            specs = Collections.unmodifiableMap(new LinkedHashMap<>(specs));
        }
    }

    public static final ProductFixture CPU_AM5 = product(101, "CPU", "AM5 CPU", 5_000_000,
            "socket", "AM5", "cpu_max_sustained_power_w", "100", "tdp_w", "65");
    public static final ProductFixture CPU_LGA1700 = product(102, "CPU", "LGA1700 CPU", 4_000_000,
            "socket", "LGA1700", "cpu_max_sustained_power_w", "150", "tdp_w", "125");
    public static final ProductFixture MOTHERBOARD_AM5 = product(201, "MOTHERBOARD", "AM5 ATX board", 4_000_000,
            "socket", "AM5", "memory_type", "DDR5", "form_factor", "ATX");
    public static final ProductFixture MOTHERBOARD_LGA1700 = product(202, "MOTHERBOARD", "LGA1700 DDR4 board", 3_000_000,
            "socket", "LGA1700", "memory_type", "DDR4", "form_factor", "MATX");
    public static final ProductFixture MEMORY_DDR5 = product(301, "MEMORY", "DDR5 kit", 2_000_000,
            "memory_type", "DDR5", "modules", "2", "capacity_gb", "32");
    public static final ProductFixture MEMORY_DDR4 = product(302, "MEMORY", "DDR4 kit", 1_000_000,
            "memory_type", "DDR4", "modules", "2", "capacity_gb", "16");
    public static final ProductFixture GPU_STANDARD = product(401, "GPU", "GPU 220W", 10_000_000,
            "length_mm", "285", "gpu_board_power_w", "220");
    public static final ProductFixture STORAGE_NVME = product(501, "STORAGE", "NVMe M.2 SSD", 2_000_000,
            "form_factor", "M2", "interface", "PCIe", "protocol", "NVMe");
    public static final ProductFixture PSU_750W = product(601, "PSU", "750W PSU", 2_000_000,
            "wattage_w", "750", "form_factor", "ATX");
    public static final ProductFixture PSU_450W = product(602, "PSU", "450W PSU", 1_000_000,
            "wattage_w", "450", "form_factor", "ATX");
    public static final ProductFixture CASE_ATX = product(701, "CASE", "ATX case", 2_000_000,
            "max_motherboard_form_factor", "ATX", "max_gpu_length_mm", "330", "max_cooler_height_mm", "165");
    public static final ProductFixture CASE_COMPACT = product(702, "CASE", "Compact case", 1_000_000,
            "max_motherboard_form_factor", "ATX", "max_gpu_length_mm", "260", "max_cooler_height_mm", "150");
    public static final ProductFixture COOLER_AM5 = product(801, "COOLER", "AM5 tower cooler", 800_000,
            "supported_sockets", "AM4,AM5,LGA1700", "height_mm", "158", "max_tdp_w", "200");

    private ProductFixtures() {}

    public static List<ProductFixture> all() {
        return List.of(CPU_AM5, CPU_LGA1700, MOTHERBOARD_AM5, MOTHERBOARD_LGA1700,
                MEMORY_DDR5, MEMORY_DDR4, GPU_STANDARD, STORAGE_NVME, PSU_750W, PSU_450W,
                CASE_ATX, CASE_COMPACT, COOLER_AM5);
    }

    private static ProductFixture product(long id, String category, String name, long price, String... pairs) {
        if (pairs.length % 2 != 0) {
            throw new IllegalArgumentException("spec key/value pairs must be even");
        }
        Map<String, String> specs = new LinkedHashMap<>();
        for (int i = 0; i < pairs.length; i += 2) {
            specs.put(pairs[i], pairs[i + 1]);
        }
        return new ProductFixture(new UUID(0, id), category, name, price, true, specs);
    }
}
