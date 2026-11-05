package vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.engine;

import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.BuildSnapshot;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.ComponentView;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.FindingKind;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.Severity;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.SpecValues;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.CompatibilityRule;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.RuleParameters;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.RuleResult;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.RuleTypeDescriptor;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Chạy rule với golden case mà không cần engine hoặc cơ sở dữ liệu; không giữ
 * trạng thái.
 */
public final class RuleTestRunner {

    private static final Comparator<ExpectedFinding> ORDER = Comparator
            .comparing((ExpectedFinding e) -> e.kind().name())
            .thenComparing(e -> e.severity().name());

    public record CaseOutcome(String name, boolean passed, List<ExpectedFinding> expected,
            List<ExpectedFinding> actual) {
    }

    /** Chỉ đạt khi có ít nhất một case và mọi case đều đạt. */
    public record TestRunResult(boolean passed, List<CaseOutcome> outcomes) {
    }

    private RuleTestRunner() {
    }

    /**
     * @param severity   mức độ rule dùng cho vi phạm (giá trị cấu hình, có thể khác
     *                   mặc định)
     * @param parameters tham số cấp bộ test; tham số riêng của case sẽ ghi đè. Có
     *                   thể là null.
     */
    public static TestRunResult run(CompatibilityRule rule, RuleTypeDescriptor descriptor, Severity severity,
            Map<String, Object> parameters, List<GoldenCase> cases) {
        Objects.requireNonNull(rule, "rule");
        Objects.requireNonNull(descriptor, "descriptor");
        Objects.requireNonNull(severity, "severity");
        Objects.requireNonNull(cases, "cases");
        if (cases.isEmpty()) {
            return new TestRunResult(false, List.of());
        }
        List<CaseOutcome> outcomes = cases.stream()
                .map(c -> runCase(rule, descriptor, severity, parameters, c))
                .toList();
        return new TestRunResult(outcomes.stream().allMatch(c -> c.passed()), outcomes);
    }

    private static CaseOutcome runCase(CompatibilityRule rule, RuleTypeDescriptor descriptor, Severity severity,
            Map<String, Object> suiteParameters, GoldenCase c) {
        List<ExpectedFinding> expected = c.expected().stream().sorted(ORDER).toList();
        List<ExpectedFinding> actual;
        try {
            RuleParameters merged = RuleParameters.validate(descriptor, merge(suiteParameters, c.parameters()));
            BuildSnapshot snapshot = new BuildSnapshot(c.components().stream()
                    .map(RuleTestRunner::toView)
                    .toList());
            actual = rule.evaluate(snapshot, merged).stream()
                    .map(r -> toExpected(r, severity, descriptor.mandatory()))
                    .sorted(ORDER)
                    .toList();
        } catch (RuntimeException ex) {
            actual = List.of(new ExpectedFinding(FindingKind.RULE_FAILURE, Severity.BLOCKING));
        }
        return new CaseOutcome(c.name(), expected.equals(actual), expected, actual);
    }

    private static Map<String, Object> merge(Map<String, Object> suite, Map<String, Object> caseParams) {
        Map<String, Object> merged = new HashMap<>();
        if (suite != null) {
            merged.putAll(suite);
        }
        if (caseParams != null) {
            merged.putAll(caseParams);
        }
        return merged;
    }

    private static ComponentView toView(ComponentInput in) {
        return new ComponentView(in.productId(), in.category(), in.name(), in.quantity(),
                SpecValues.of(in.specs()));
    }

    private static ExpectedFinding toExpected(RuleResult result, Severity severity, boolean mandatory) {
        if (result instanceof RuleResult.Violation) {
            return new ExpectedFinding(FindingKind.RULE_VIOLATION, severity);
        }
        if (mandatory) {
            return new ExpectedFinding(FindingKind.MISSING_CRITICAL_DATA, Severity.BLOCKING);
        }
        return new ExpectedFinding(FindingKind.MISSING_DATA, Severity.WARNING);
    }
}
