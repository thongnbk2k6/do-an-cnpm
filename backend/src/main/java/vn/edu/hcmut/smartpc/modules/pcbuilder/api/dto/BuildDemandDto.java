package vn.edu.hcmut.smartpc.modules.pcbuilder.api.dto;

import java.util.Objects;
import java.util.UUID;

// Thống kê số lượt linh kiện được chọn trong các cấu hình cho Reporting.
public record BuildDemandDto(UUID productId, String categoryCode, long selectionCount) {

    public BuildDemandDto {
        Objects.requireNonNull(productId, "productId cannot be null");
        Objects.requireNonNull(categoryCode, "categoryCode cannot be null");
        if (selectionCount < 0) {
            throw new IllegalArgumentException("selectionCount cannot be negative.");
        }
    }

}
