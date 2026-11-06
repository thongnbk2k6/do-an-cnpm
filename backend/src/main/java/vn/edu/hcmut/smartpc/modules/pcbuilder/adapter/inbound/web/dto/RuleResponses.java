package vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.inbound.web.dto;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.FindingKind;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.ProductCategory;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.Severity;

/** DTO đầu ra của API quản trị rule (API-56..62). */
public final class RuleResponses {

    private RuleResponses() {
    }

    public record RuleResponse(UUID id, String ruleCode, String name, String description, String messageTemplate,
                               String suggestedAction, Severity defaultSeverity, boolean mandatory, boolean active,
                               Map<String, Long> parameters, long version, Instant updatedAt) {
    }

    public record ComponentResponse(UUID productId, ProductCategory category, Map<String, String> specs) {
    }

    public record SnapshotResponse(List<ComponentResponse> components) {
    }

    public record ExpectedFindingResponse(FindingKind kind, Severity severity) {
    }

    public record TestCaseResponse(UUID id, String name, String description, SnapshotResponse payload,
                                   List<ExpectedFindingResponse> expectedFindings, Instant createdAt) {
    }

    /** API-57. */
    public record RuleDetailResponse(RuleResponse rule, List<TestCaseResponse> testCases) {
    }

    public record CaseResultResponse(String caseKey, String name, String source, boolean passed, String reason) {
    }

    /** API-61. */
    public record TestRunResponse(String ruleCode, boolean passed, int total, int passedCount, int failedCount,
                                  List<CaseResultResponse> cases) {
    }
}
