package vn.edu.hcmut.smartpc.modules.recommendation.domain.model;

import java.util.Objects;
import java.util.UUID;

public record CandidateLine(ProductCategory category, UUID productId, int quantity) {

    public CandidateLine {
        Objects.requireNonNull(category, "category");
        Objects.requireNonNull(productId, "productId");
    }
}
