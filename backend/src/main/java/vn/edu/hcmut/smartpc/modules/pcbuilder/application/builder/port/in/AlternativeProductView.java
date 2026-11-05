package vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.in;

import java.util.Objects;
import java.util.UUID;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.ProductCategory;

public record AlternativeProductView(UUID id, ProductCategory category, String name, long unitPriceVnd,
                                     int availableQuantity) {

    public AlternativeProductView {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(category, "category");
        Objects.requireNonNull(name, "name");
    }
}
