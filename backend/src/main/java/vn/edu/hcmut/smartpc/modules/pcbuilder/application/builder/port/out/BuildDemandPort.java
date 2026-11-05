package vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.out;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.ProductCategory;

// Cổng truy vấn thống kê số lần linh kiện được chọn trong các cấu hình đã lưu.
public interface BuildDemandPort {

    List<DemandRow> topSelectedComponents(Instant from, Instant to, int limit);

    record DemandRow(UUID productId, ProductCategory category, long selectionCount) {
    }
}
