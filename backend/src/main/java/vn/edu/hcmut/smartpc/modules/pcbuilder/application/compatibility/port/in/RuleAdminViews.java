package vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.port.in;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.BuildSnapshot;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.Severity;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.ExpectedFinding;

/** View trả về của quản trị rule (plan §4.6). */
public final class RuleAdminViews {

    private RuleAdminViews() {
    }

    /** API-56: tóm tắt trong danh sách. Không gồm parameters, messageTemplate và suggestedAction. */
    public record RuleSummaryView(UUID id, String ruleCode, String name, Severity defaultSeverity,
                                  boolean mandatory, boolean active, long version, Instant updatedAt) {
    }

    /** Chi tiết một rule (trong API-57, và trả về sau khi đổi trạng thái/tham số ở API-58, API-62). */
    public record RuleView(UUID id, String ruleCode, String name, String description, String messageTemplate,
                           String suggestedAction, Severity defaultSeverity, boolean mandatory, boolean active,
                           Map<String, Long> parameters, long version, Instant updatedAt) {
    }

    /** API-59, API-60: một test case. */
    public record TestCaseView(UUID id, String name, String description, BuildSnapshot payload,
                               List<ExpectedFinding> expectedFindings, Instant createdAt) {
    }

    /** API-57: chi tiết rule kèm toàn bộ test case trong CSDL của rule đó. */
    public record RuleDetailView(RuleView rule, List<TestCaseView> testCases) {
        public RuleDetailView {
            testCases = List.copyOf(testCases);
        }
    }
}
