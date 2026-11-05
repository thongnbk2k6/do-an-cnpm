package vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.out;

import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.ProductCategory;

// Góc nhìn sản phẩm Catalog cho module Builder.
public record ProductView(UUID id, ProductCategory category, String name, long unitPriceVnd,
                          boolean active, int availableQuantity, Map<String, String> specs) {

    public ProductView {
        Objects.requireNonNull(id, "id cannot be null");
        Objects.requireNonNull(category, "category cannot be null");
        Objects.requireNonNull(name, "name cannot be null");
        if (unitPriceVnd < 0 || availableQuantity < 0) {
            throw new IllegalArgumentException("Price and stock must not be negative.");
        }
        specs = specs == null ? Map.of() : Map.copyOf(specs);
    }

    public ProductView(UUID id, ProductCategory category, String name, long unitPriceVnd,
                       int availableQuantity, Map<String, String> specs) {
        this(id, category, name, unitPriceVnd, true, availableQuantity, specs);
    }
}
