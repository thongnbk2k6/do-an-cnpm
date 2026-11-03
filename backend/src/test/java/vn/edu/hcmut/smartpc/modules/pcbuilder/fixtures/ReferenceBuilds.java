package vn.edu.hcmut.smartpc.modules.pcbuilder.fixtures;

import java.util.List;
import vn.edu.hcmut.smartpc.modules.pcbuilder.fixtures.ProductFixtures.ProductFixture;

/** Các cấu hình tham chiếu dùng chung cho test Builder và Compatibility. */
public final class ReferenceBuilds {

    public record Component(ProductFixture product, int quantity) {}

    private ReferenceBuilds() {}

    /** Với tải nền 50 W và biên an toàn 15% theo plan, công suất ước tính là 426 W. */
    public static List<Component> validAm5() {
        return List.of(one(ProductFixtures.CPU_AM5), one(ProductFixtures.MOTHERBOARD_AM5),
                one(ProductFixtures.MEMORY_DDR5), one(ProductFixtures.GPU_STANDARD),
                one(ProductFixtures.STORAGE_NVME), one(ProductFixtures.PSU_750W),
                one(ProductFixtures.CASE_ATX), one(ProductFixtures.COOLER_AM5));
    }

    public static List<Component> cpuSocketMismatch() {
        return replace(validAm5(), ProductFixtures.CPU_LGA1700);
    }

    public static List<Component> memoryTypeMismatch() {
        return replace(validAm5(), ProductFixtures.MEMORY_DDR4);
    }

    public static List<Component> gpuTooLongForCase() {
        return replace(validAm5(), ProductFixtures.CASE_COMPACT);
    }

    public static List<Component> psuUndersized() {
        return replace(validAm5(), ProductFixtures.PSU_450W);
    }

    private static Component one(ProductFixture product) {
        return new Component(product, 1);
    }

    private static List<Component> replace(List<Component> components, ProductFixture replacement) {
        return components.stream()
                .map(component -> component.product().categoryCode().equals(replacement.categoryCode())
                        ? new Component(replacement, component.quantity())
                        : component)
                .toList();
    }
}
