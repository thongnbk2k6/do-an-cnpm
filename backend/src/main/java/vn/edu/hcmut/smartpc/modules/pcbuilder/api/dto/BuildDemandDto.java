package vn.edu.hcmut.smartpc.modules.pcbuilder.api.dto;

import java.util.Objects;
import java.util.UUID;

/** Tổng số lượt chọn của một sản phẩm trong Catalog. */
public record BuildDemandDto(
        UUID productId,
        String categoryCode,
        String productName,
        long selectedQuantity) {

    public BuildDemandDto {
        Objects.requireNonNull(productId, "productId");
        Objects.requireNonNull(categoryCode, "categoryCode");
        Objects.requireNonNull(productName, "productName");
        if (selectedQuantity < 0) {
            throw new IllegalArgumentException("selectedQuantity cannot be negative");
        }
    }
}
