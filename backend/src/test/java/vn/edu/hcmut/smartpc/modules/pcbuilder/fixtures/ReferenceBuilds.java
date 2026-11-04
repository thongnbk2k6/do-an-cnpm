package vn.edu.hcmut.smartpc.modules.pcbuilder.fixtures;

import static vn.edu.hcmut.smartpc.modules.pcbuilder.fixtures.ProductFixtures.*;

import vn.edu.hcmut.smartpc.modules.pcbuilder.fixtures.ProductFixtures.ProductFixture;
import java.util.List;

/** Cấu hình tham chiếu dùng kiểm thử Compatibility và Builder. */
public final class ReferenceBuilds {

    /** Một linh kiện trong cấu hình; Builder có thể dùng lại cấu trúc này ở Phase 3. */
    public record Component(ProductFixture product, int quantity) {}

    private ReferenceBuilds() {}

    /**
     * Cấu hình AM5 hợp lệ. Kỳ vọng: không có BLOCKING, MISSING_DATA hay RULE_FAILURE.
     * Công suất PSU: 50 + 142 + 220 = 412 W; nhân 1,15 và làm tròn lên được 474 W, nhỏ hơn 750 W.
     */
    public static List<Component> valid() {
        return List.of(
                one(CPU_AM5_7700), one(MB_AM5_B650), one(MEM_DDR5_32), one(GPU_RTX4070S),
                one(STO_NVME_1TB), one(PSU_750_ATX), one(CASE_MID_ATX), one(COOLER_TOWER_6));
    }

    /** Kỳ vọng: CPU_MOTHERBOARD_SOCKET ở mức BLOCKING. */
    public static List<Component> cpuSocketMismatch() {
        return replace(valid(), CPU_LGA1700_14600K);
    }

    /** Kỳ vọng: MEMORY_TYPE ở mức BLOCKING. */
    public static List<Component> memoryTypeMismatch() {
        return replace(valid(), MEM_DDR4_16);
    }

    /** Kỳ vọng: GPU_LENGTH ở mức BLOCKING (285 mm lớn hơn 260 mm). */
    public static List<Component> gpuTooLongForCase() {
        return replace(valid(), CASE_COMPACT_ATX);
    }

    /** Kỳ vọng: PSU_WATTAGE ở mức BLOCKING (cần 474 W, PSU chỉ có 450 W). */
    public static List<Component> psuUndersized() {
        return replace(valid(), PSU_450_ATX);
    }

    /** Kỳ vọng: STORAGE_INTERFACE ở mức BLOCKING. */
    public static List<Component> storageUnsupportedM2Sata() {
        return replace(valid(), STO_M2_SATA_UNSUPPORTED);
    }

    /** Kỳ vọng: PSU_WATTAGE có MISSING_DATA ở mức WARNING; cấu hình vẫn hợp lệ nhưng chưa xác minh đầy đủ. */
    public static List<Component> cpuMissingPowerData() {
        return replace(valid(), CPU_AM5_NO_POWER_DATA);
    }

    private static Component one(ProductFixture product) {
        return new Component(product, 1);
    }

    private static List<Component> replace(List<Component> build, ProductFixture replacement) {
        return build.stream()
                .map(c -> c.product().category() == replacement.category()
                        ? new Component(replacement, c.quantity())
                        : c)
                .toList();
    }
}
