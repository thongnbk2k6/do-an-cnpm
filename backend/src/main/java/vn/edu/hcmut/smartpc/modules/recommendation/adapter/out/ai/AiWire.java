package vn.edu.hcmut.smartpc.modules.recommendation.adapter.out.ai;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class AiWire {

    private AiWire() {
    }

    public record ExtractRequest(String prompt) {
    }

    public record ConstraintsWire(Long budgetVnd, String useCase, String resolution,
                                  List<String> preferredBrands, List<String> priorities) {
    }

    public record PoolItem(UUID productId, String category, String name, long unitPriceVnd,
                           Map<String, String> specs, String brand, int availableQuantity) {
    }

    public record RecommendRequest(ConstraintsWire constraints, List<PoolItem> candidatePool, int maxCandidates) {
    }

    public record RecommendResponse(List<CandidateWire> candidates) {
    }

    public record CandidateWire(String explanation, List<LineWire> lines) {
    }

    public record LineWire(String category, String productId, Integer quantity) {
    }
}
