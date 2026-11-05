package vn.edu.hcmut.smartpc.modules.pcbuilder.domain.builder.model;

import java.util.Objects;
import java.util.UUID;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.ProductCategory;

public record BuildItem(UUID productId, ProductCategory category, int quantity) {

    public BuildItem {
        Objects.requireNonNull(productId, "productId");
        Objects.requireNonNull(category, "category");
        if (quantity < 1 || quantity > 8) {
            throw new IllegalArgumentException("quantity must be between 1 and 8");
        }
    }
}
