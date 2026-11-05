package vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.in.ComponentDemandUseCase;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.out.BuildDemandPort;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.error.BuildErrorCode;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.error.DomainException;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.error.FieldIssue;

// Thống kê nhu cầu linh kiện từ các build đã lưu cho module Reporting.
public final class ComponentDemandService implements ComponentDemandUseCase {

    private final BuildDemandPort demand;

    public ComponentDemandService(BuildDemandPort demand) {
        this.demand = Objects.requireNonNull(demand, "demand cannot be null");
    }

    @Override
    public List<ComponentDemandView> topSelected(Instant from, Instant to, int limit) {
        Objects.requireNonNull(from, "from cannot be null");
        Objects.requireNonNull(to, "to cannot be null");
        List<FieldIssue> issues = new ArrayList<>();
        if (!from.isBefore(to)) {
            issues.add(new FieldIssue("from", "The 'from' timestamp must be strictly before 'to'."));
        }
        if (limit < 1 || limit > MAX_LIMIT) {
            issues.add(new FieldIssue("limit", "Limit must be between 1 and " + MAX_LIMIT + "."));
        }
        if (!issues.isEmpty()) {
            throw new DomainException(BuildErrorCode.VALIDATION_FAILED,
                    "Invalid parameters for demand query.", Map.of(), issues);
        }
        return demand.topSelectedComponents(from, to, limit).stream()
                .map(row -> new ComponentDemandView(row.productId(), row.category(), row.selectionCount()))
                .toList();
    }
}
