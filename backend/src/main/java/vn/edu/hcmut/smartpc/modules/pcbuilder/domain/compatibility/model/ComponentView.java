package vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model;

import java.util.LinkedHashMap;
import java.util.Map;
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

    public ComponentView(UUID productId, ProductCategory category, String name, int quantity, Map<String, ?> specs) {
        this(productId, category,
                name != null && !name.isBlank() ? name : (category != null ? category.name() : "Component"),
                quantity > 0 ? quantity : 1,
                SpecValues.of(toStringMap(specs)));
    }

    public ComponentView(UUID productId, ProductCategory category, Map<String, ?> specs) {
        this(productId, category, category != null ? category.name() : "Component", 1, specs);
    }

    private static Map<String, String> toStringMap(Map<String, ?> map) {
        if (map == null) {
            return Map.of();
        }
        Map<String, String> result = new LinkedHashMap<>();
        map.forEach((k, v) -> {
            if (k != null && v != null) {
                result.put(k, String.valueOf(v));
            }
        });
        return result;
    }
}
