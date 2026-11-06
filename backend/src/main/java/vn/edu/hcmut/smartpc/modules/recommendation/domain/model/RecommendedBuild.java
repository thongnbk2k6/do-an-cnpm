package vn.edu.hcmut.smartpc.modules.recommendation.domain.model;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

public record RecommendedBuild(String explanation, List<Item> items, BuildEvaluation evaluation) {

    public RecommendedBuild {
        Objects.requireNonNull(items, "items");
        Objects.requireNonNull(evaluation, "evaluation");
        explanation = explanation == null ? "" : explanation;
        items = List.copyOf(items);
    }

    public record Item(ProductCategory category, UUID productId, String name, int quantity, long unitPriceVnd) {
    }
}
