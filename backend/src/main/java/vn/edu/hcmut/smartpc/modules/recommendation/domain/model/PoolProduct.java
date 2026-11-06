package vn.edu.hcmut.smartpc.modules.recommendation.domain.model;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

public record PoolProduct(UUID productId, ProductCategory category, String name, long unitPriceVnd,
                          boolean active, int availableQuantity, Map<String, String> specs, String brand) {

    public PoolProduct {
        Objects.requireNonNull(productId, "productId");
        Objects.requireNonNull(category, "category");
        Objects.requireNonNull(name, "name");
        brand = brand == null ? "" : brand;
        if (unitPriceVnd < 0) {
            throw new IllegalArgumentException("unitPriceVnd must not be negative");
        }
        if (availableQuantity < 0) {
            throw new IllegalArgumentException("availableQuantity must not be negative");
        }
        specs = specs == null ? Map.of() : Collections.unmodifiableMap(new LinkedHashMap<>(specs));
    }

    public PoolProduct(UUID productId, ProductCategory category, String name, long unitPriceVnd,
                       boolean active, int availableQuantity, Map<String, String> specs) {
        this(productId, category, name, unitPriceVnd, active, availableQuantity, specs, "");
    }

    public boolean purchasable() {
        return active && availableQuantity > 0;
    }
}
