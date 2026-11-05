package vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.in;

import java.util.List;
import java.util.UUID;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.ProductCategory;

// Cổng vào cho nghiệp vụ gợi ý linh kiện thay thế (API-27 và Guest stateless).
public interface SuggestAlternativesUseCase {

    int DEFAULT_LIMIT = 10;
    int MAX_LIMIT = 20;

    List<AlternativeView> forSavedBuild(UUID customerId, UUID buildId, UUID productId, int limit);

    List<AlternativeView> forCandidateBuild(List<BuildLine> lines, UUID replaceProductId, Long targetBudgetVnd, int limit);

    record AlternativeView(UUID productId, ProductCategory category, String name, long unitPriceVnd,
                           int availableQuantity, long buildTotalVnd, Long budgetDifferenceVnd,
                           boolean fullyVerified) {
    }
}
