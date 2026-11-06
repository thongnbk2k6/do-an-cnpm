package vn.edu.hcmut.smartpc.modules.recommendation.application.port.in;

import java.util.List;
import java.util.UUID;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.model.Constraints;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.model.RecommendationStatus;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.model.RecommendedBuild;

public final class RecommendationViews {

    private RecommendationViews() {
    }

    public record StartRecommendationView(UUID id, RecommendationStatus status, String prompt,
                                          Constraints constraints, List<String> missingCriticalConstraints) {
    }

    public record RecommendationOutcomeView(UUID requestId, RecommendationStatus status, Constraints constraints,
                                            List<RecommendedBuild> builds, int repairIterations) {
    }

    public record GuidedFallbackView(UUID requestId, RecommendationStatus status, Constraints prefill, String prompt) {
    }

    public record RecommendationDetailView(UUID id, RecommendationStatus status, String prompt,
                                           Constraints constraints, List<RecommendedBuild> builds) {
    }
}
