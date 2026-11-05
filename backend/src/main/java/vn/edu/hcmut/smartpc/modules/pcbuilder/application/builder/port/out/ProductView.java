package vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.out;

import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.ProductCategory;

public record ProductView(UUID id, ProductCategory category, String name, long unitPriceVnd,
                          int availableQuantity, Map<String, String> specs) {

    public ProductView {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(category, "category");
        Objects.requireNonNull(name, "name");
        if (unitPriceVnd < 0 || availableQuantity < 0) {
            throw new IllegalArgumentException("Price and stock must not be negative.");
        }
        specs = Map.copyOf(specs);
    }
}
