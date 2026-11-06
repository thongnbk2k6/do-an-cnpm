package vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.inbound.web.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.FindingKind;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.ProductCategory;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.Severity;

/** DTO đầu vào của API quản trị rule (API-58, API-59, API-62). */
public final class RuleRequests {

    private RuleRequests() {
    }

    /** API-58: Tham số rule. */
    public record ParametersRequest(@NotNull Map<String, Long> parameters) {
    }

    /** API-62: Bật/tắt trạng thái rule. */
    public record StatusRequest(@NotNull Boolean active) {
    }

    /** API-59: Thêm test case mới. */
    public record TestCaseRequest(@NotBlank @Size(max = 150) String name,
                                  @Size(max = 1000) String description,
                                  @NotNull @Valid SnapshotRequest payload,
                                  @NotNull @Valid List<ExpectedFindingRequest> expectedFindings) {
    }

    public record SnapshotRequest(@NotNull @Size(max = 16) @Valid List<ComponentRequest> components) {
    }

    public record ComponentRequest(@NotNull UUID productId, @NotNull ProductCategory category,
                                   Map<String, String> specs) {
    }

    public record ExpectedFindingRequest(@NotNull FindingKind kind, @NotNull Severity severity) {
    }
}
