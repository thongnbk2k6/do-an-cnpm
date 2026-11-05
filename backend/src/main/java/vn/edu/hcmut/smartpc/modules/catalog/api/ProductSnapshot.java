package vn.edu.hcmut.smartpc.modules.catalog.api;

import java.util.Map;
import java.util.Objects;
import java.util.UUID;

public record ProductSnapshot(UUID id, String categoryCode, String name, long unitPriceVnd,
                              int availableQuantity, Map<String, String> specs) {

    public ProductSnapshot {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(categoryCode, "categoryCode");
        Objects.requireNonNull(name, "name");
        if (unitPriceVnd < 0 || availableQuantity < 0) {
            throw new IllegalArgumentException("Product price and stock must not be negative.");
        }
        specs = Map.copyOf(specs);
    }
}
