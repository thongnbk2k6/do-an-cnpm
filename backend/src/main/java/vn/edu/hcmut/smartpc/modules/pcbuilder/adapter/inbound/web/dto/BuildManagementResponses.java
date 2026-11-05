package vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.inbound.web.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.ProductCategory;

public final class BuildManagementResponses {
    private BuildManagementResponses() { }

    public record ItemResponse(UUID productId, ProductCategory category, int quantity) { }

    public record BuildResponse(UUID id, String name, Long targetBudgetVnd, long version,
                                List<ItemResponse> items, Instant createdAt, Instant updatedAt) {
        public BuildResponse { items = List.copyOf(items); }
    }

    public record BuildDetailResponse(BuildResponse build, BuildEvaluationResponse evaluation) { }

    public record AddItemResponse(BuildResponse build, UUID replacedProductId) { }

    public record PageResponse<T>(List<T> content, int page, int size, long totalElements, long totalPages) {
        public PageResponse { content = List.copyOf(content); }
    }
}
