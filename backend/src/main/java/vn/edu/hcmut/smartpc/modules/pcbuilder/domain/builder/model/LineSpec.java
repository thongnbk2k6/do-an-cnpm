package vn.edu.hcmut.smartpc.modules.pcbuilder.domain.builder.model;

import java.util.Objects;
import java.util.UUID;

public record LineSpec(UUID productId, int quantity) {

    public LineSpec {
        Objects.requireNonNull(productId, "productId");
    }
}
