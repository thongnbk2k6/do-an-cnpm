package vn.edu.hcmut.smartpc.modules.pcbuilder.api.dto;

import java.util.Objects;
import java.util.UUID;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.ProductCategory;

// Thống kê số lượt linh kiện được chọn trong các cấu hình cho Reporting.
public record BuildDemandDto(UUID productId, ProductCategory category, long selectionCount) {

    public BuildDemandDto {
        Objects.requireNonNull(productId, "productId cannot be null");
        Objects.requireNonNull(category, "category cannot be null");
        if (selectionCount < 0) {
            throw new IllegalArgumentException("selectionCount cannot be negative.");
        }
    }

    public String categoryCode() {
        return category.name();
    }
}
