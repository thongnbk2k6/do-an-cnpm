package vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.in;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.ProductCategory;

// Cổng vào cho nghiệp vụ thống kê nhu cầu linh kiện cho Reporting (FR-33).
public interface ComponentDemandUseCase {

    int MAX_LIMIT = 50;

    List<ComponentDemandView> topSelected(Instant from, Instant to, int limit);

    record ComponentDemandView(UUID productId, ProductCategory category, long selectionCount) {
    }
}
