package vn.edu.hcmut.smartpc.modules.recommendation.domain.model;

import java.util.List;
import java.util.Objects;

public record RecommendationResult(List<RecommendedBuild> builds, int repairIterations) {

    public RecommendationResult {
        Objects.requireNonNull(builds, "builds");
        builds = List.copyOf(builds);
        if (repairIterations < 0) {
            throw new IllegalArgumentException("repairIterations must not be negative");
        }
    }
}
