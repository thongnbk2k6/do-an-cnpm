package vn.edu.hcmut.smartpc.modules.pcbuilder.api.dto;

import java.util.Objects;
import java.util.UUID;

// Dòng linh kiện đầu vào từ module ngoài (giỏ hàng Commerce hoặc đề xuất AI).
public record BuildLineItemDto(UUID productId, int quantity) {

    public BuildLineItemDto {
        Objects.requireNonNull(productId, "productId cannot be null");
        if (quantity < 1) {
            throw new IllegalArgumentException("Quantity must be positive.");
        }
    }
}
