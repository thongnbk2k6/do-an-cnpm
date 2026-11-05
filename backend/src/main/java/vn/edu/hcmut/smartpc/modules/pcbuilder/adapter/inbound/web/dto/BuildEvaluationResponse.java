package vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.inbound.web.dto;

import java.util.List;
import java.util.UUID;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.ProductCategory;

public record BuildEvaluationResponse(List<LineResponse> lines, long totalPriceVnd, Long budgetDifferenceVnd,
                                      boolean complete, boolean valid, boolean fullyVerified,
                                      List<ProductCategory> missingCategories, PowerResponse power,
                                      List<IssueResponse> issues) {

    public BuildEvaluationResponse {
        lines = List.copyOf(lines);
        missingCategories = List.copyOf(missingCategories);
        issues = List.copyOf(issues);
    }

    public record LineResponse(UUID productId, ProductCategory category, String name, long unitPriceVnd,
                               int quantity, long lineTotalVnd, boolean available) {
    }

    public record PowerResponse(Long sustainedLoadW, Long requiredPsuW, Long psuW) {
    }

    public record IssueResponse(String kind, String severity, String code, List<UUID> productIds,
                                String message, String suggestedAction) {
        public IssueResponse {
            productIds = List.copyOf(productIds);
        }
    }
}
