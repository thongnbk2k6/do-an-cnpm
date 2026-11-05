package vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.in;

import java.util.Objects;
import java.util.UUID;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.ProductCategory;

public record LineEvaluation(UUID productId, ProductCategory category, String name, long unitPriceVnd,
                             int quantity, long lineTotalVnd, boolean available) {

    public LineEvaluation {
        Objects.requireNonNull(productId, "productId");
        Objects.requireNonNull(category, "category");
        Objects.requireNonNull(name, "name");
    }
}
