package vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.in;

import java.util.List;
import java.util.UUID;

public final class BuildCommands {
    private BuildCommands() { }

    public record CreateBuild(String name, Long targetBudgetVnd, List<BuildLine> items) {
        public CreateBuild { items = List.copyOf(items); }
    }

    public record UpdateBuild(String name, Long targetBudgetVnd, boolean clearTargetBudget) { }

    public record AddItem(UUID productId, int quantity) { }

    public record UpdateItem(UUID newProductId, Integer quantity) { }
}
