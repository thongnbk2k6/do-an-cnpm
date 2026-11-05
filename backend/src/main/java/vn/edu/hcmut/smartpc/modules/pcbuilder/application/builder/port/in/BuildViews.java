package vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.in;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.ProductCategory;

public final class BuildViews {
    private BuildViews() { }

    public record ItemView(UUID productId, ProductCategory category, int quantity) { }

    public record BuildView(UUID id, String name, Long targetBudgetVnd, long version, List<ItemView> items,
                            Instant createdAt, Instant updatedAt) {
        public BuildView { items = List.copyOf(items); }
    }

    public record BuildDetailView(BuildView build, BuildEvaluationView evaluation) { }

    public record AddItemResult(BuildView build, UUID replacedProductId) { }
}
