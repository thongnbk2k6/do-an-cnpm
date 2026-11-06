package vn.edu.hcmut.smartpc.modules.recommendation.adapter.inbound.web.dto;

import java.util.List;
import java.util.UUID;
import vn.edu.hcmut.smartpc.modules.recommendation.adapter.inbound.web.dto.RecommendationRequests.ConstraintsDto;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.model.RecommendationStatus;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.model.ProductCategory;

public final class RecommendationResponses {

    private RecommendationResponses() {
    }

    public record StartResponse(UUID id, RecommendationStatus status, String prompt, ConstraintsDto constraints,
                                List<String> missingCriticalConstraints) {
    }

    public record StartFallbackResponse(UUID id, RecommendationStatus status, String prompt,
                                        ConstraintsDto constraints) {
    }

    public record OutcomeResponse(UUID requestId, RecommendationStatus status, List<BuildDto> builds,
                                  int repairIterations) {
    }

    public record OutcomeFallbackResponse(UUID requestId, RecommendationStatus status, ConstraintsDto constraints) {
    }

    public record GuidedFallbackResponse(UUID requestId, RecommendationStatus status, ConstraintsDto prefill,
                                         String prompt) {
    }

    public record DetailResponse(UUID id, RecommendationStatus status, String prompt, ConstraintsDto constraints,
                                 List<BuildDto> builds) {
    }

    public record BuildDto(long totalPriceVnd, Long budgetDifferenceVnd, String explanation, List<ItemDto> items,
                           ValidationDto validation) {
    }

    public record ItemDto(ProductCategory category, UUID productId, String name, int quantity, long unitPriceVnd) {
    }

    public record ValidationDto(boolean complete, boolean valid, boolean fullyVerified, boolean withinBudget,
                                boolean available, List<IssueDto> issues) {
    }

    public record IssueDto(String kind, String severity, String code, List<UUID> productIds, String message,
                           String suggestedAction) {
    }
}
