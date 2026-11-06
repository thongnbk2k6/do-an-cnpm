package vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.in;

import java.util.List;
import java.util.UUID;

// Cổng vào cho nghiệp vụ gợi ý linh kiện thay thế (API-27 và Guest stateless).
public interface SuggestAlternativesUseCase {

    int DEFAULT_LIMIT = 5;
    int MAX_LIMIT = 20;

    List<AlternativeEvaluationView> forSavedBuild(UUID customerId, UUID buildId, UUID productId, int limit);

    List<AlternativeEvaluationView> forCandidateBuild(List<BuildLine> lines, UUID replaceProductId,
                                                     Long targetBudgetVnd, int limit);
}
