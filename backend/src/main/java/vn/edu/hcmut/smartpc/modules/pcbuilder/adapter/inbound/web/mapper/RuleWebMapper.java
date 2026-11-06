package vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.inbound.web.mapper;

import java.util.List;
import java.util.Map;
import vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.inbound.web.dto.RuleRequests.ExpectedFindingRequest;
import vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.inbound.web.dto.RuleRequests.SnapshotRequest;
import vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.inbound.web.dto.RuleRequests.TestCaseRequest;
import vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.inbound.web.dto.RuleResponses.CaseResultResponse;
import vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.inbound.web.dto.RuleResponses.ComponentResponse;
import vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.inbound.web.dto.RuleResponses.ExpectedFindingResponse;
import vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.inbound.web.dto.RuleResponses.RuleDetailResponse;
import vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.inbound.web.dto.RuleResponses.RuleResponse;
import vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.inbound.web.dto.RuleResponses.SnapshotResponse;
import vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.inbound.web.dto.RuleResponses.TestCaseResponse;
import vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.inbound.web.dto.RuleResponses.TestRunResponse;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.port.in.RuleAdminCommands.NewTestCase;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.port.in.RuleAdminViews.RuleDetailView;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.port.in.RuleAdminViews.RuleSummaryView;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.port.in.RuleAdminViews.RuleView;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.port.in.RuleAdminViews.TestCaseView;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.BuildSnapshot;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.ComponentView;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.ExpectedFinding;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.RuleTestReport;

/** Ánh xạ DTO web và khung nhìn ứng dụng cho quản trị rule, không chứa nghiệp vụ. */
public final class RuleWebMapper {

    private RuleWebMapper() {
    }

    public static NewTestCase toNewTestCase(TestCaseRequest request) {
        return new NewTestCase(request.name(), request.description(), toSnapshot(request.payload()),
                toExpected(request.expectedFindings()));
    }

    public static RuleResponse toRuleResponse(RuleView view) {
        return new RuleResponse(view.id(), view.ruleCode(), view.name(), view.description(), view.messageTemplate(),
                view.suggestedAction(), view.defaultSeverity(), view.mandatory(), view.active(), view.parameters(),
                view.version(), view.updatedAt());
    }

    public static RuleResponse toRuleResponse(RuleSummaryView view) {
        return new RuleResponse(view.id(), view.ruleCode(), view.name(), null, null,
                null, view.defaultSeverity(), view.mandatory(), view.active(), Map.of(),
                view.version(), view.updatedAt());
    }

    public static RuleDetailResponse toDetailResponse(RuleDetailView view) {
        return new RuleDetailResponse(toRuleResponse(view.rule()),
                view.testCases().stream().map(RuleWebMapper::toTestCaseResponse).toList());
    }

    public static TestCaseResponse toTestCaseResponse(TestCaseView view) {
        return new TestCaseResponse(view.id(), view.name(), view.description(), toSnapshotResponse(view.payload()),
                view.expectedFindings().stream().map(RuleWebMapper::toExpectedResponse).toList(),
                view.createdAt());
    }

    public static TestRunResponse toTestRunResponse(RuleTestReport report) {
        List<CaseResultResponse> cases = report.cases().stream()
                .map(c -> new CaseResultResponse(c.caseKey(), c.name(), c.source().name(), c.passed(), c.reason()))
                .toList();
        return new TestRunResponse(report.ruleCode(), report.allPassed(), report.total(), report.passedCount(),
                report.failedCount(), cases);
    }

    static BuildSnapshot toSnapshot(SnapshotRequest request) {
        if (request == null || request.components() == null) {
            return new BuildSnapshot(List.of());
        }
        List<ComponentView> components = request.components().stream()
                .map(c -> new ComponentView(c.productId(), c.category(),
                        c.specs() == null ? Map.of() : c.specs()))
                .toList();
        return new BuildSnapshot(components);
    }

    static List<ExpectedFinding> toExpected(List<ExpectedFindingRequest> requests) {
        if (requests == null) {
            return List.of();
        }
        return requests.stream()
                .map(r -> new ExpectedFinding(r.kind(), r.severity()))
                .toList();
    }

    private static SnapshotResponse toSnapshotResponse(BuildSnapshot snapshot) {
        if (snapshot == null || snapshot.components() == null) {
            return new SnapshotResponse(List.of());
        }
        List<ComponentResponse> components = snapshot.components().stream()
                .map(c -> new ComponentResponse(c.productId(), c.category(), c.specs().asMap()))
                .toList();
        return new SnapshotResponse(components);
    }

    private static ExpectedFindingResponse toExpectedResponse(ExpectedFinding finding) {
        return new ExpectedFindingResponse(finding.kind(), finding.severity());
    }
}
