package vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model;

import java.util.Objects;
import java.util.UUID;

public record ComponentView(
    UUID productId,
    ProductCategory category,
    String name,
    int quantity,
    SpecValues specs
) {

    public ComponentView {
        Objects.requireNonNull(productId, "productId");
        Objects.requireNonNull(category, "category");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(specs, "specs");
        if (quantity < 1) {
            throw new IllegalArgumentException("quantity must be >= 1");
        }
    }
}
