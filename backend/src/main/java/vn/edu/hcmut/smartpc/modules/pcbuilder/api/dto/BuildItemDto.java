package vn.edu.hcmut.smartpc.modules.pcbuilder.api.dto;

import java.util.Objects;
import java.util.UUID;

/** Dòng linh kiện bất biến được trả qua ranh giới module PC Builder. */
public record BuildItemDto(
        UUID productId,
        String categoryCode,
        String productName,
        int quantity,
        long unitPriceVnd) {

    public BuildItemDto {
        Objects.requireNonNull(productId, "productId");
        Objects.requireNonNull(categoryCode, "categoryCode");
        Objects.requireNonNull(productName, "productName");
        if (quantity < 1) {
            throw new IllegalArgumentException("quantity must be positive");
        }
        if (unitPriceVnd < 0) {
            throw new IllegalArgumentException("unitPriceVnd cannot be negative");
        }
    }
}
