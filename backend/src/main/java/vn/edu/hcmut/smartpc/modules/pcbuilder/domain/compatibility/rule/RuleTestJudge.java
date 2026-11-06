package vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule;

import java.util.List;
import java.util.Objects;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.CompatibilityReport;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.FindingKind;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.Severity;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.RuleTestReport.CaseResult;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.RuleTestReport.TestSource;

/**
 * Trọng tài so khớp kết quả chạy engine với kỳ vọng của test case.
 * So khớp theo đa tập hợp (multiset) của chữ ký kind/severity của rule đang kiểm, bỏ qua thứ tự và thông điệp hiển thị.
 */
public final class RuleTestJudge {

    private RuleTestJudge() {
    }

    public static CaseResult judge(String caseKey, String name, TestSource source, String ruleCode,
                                   List<ExpectedFinding> expected, CompatibilityReport report) {
        Objects.requireNonNull(caseKey, "caseKey");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(ruleCode, "ruleCode");
        Objects.requireNonNull(expected, "expected");
        Objects.requireNonNull(report, "report");

        boolean crashed = report.findings().stream()
                .anyMatch(f -> f.kind() == FindingKind.RULE_FAILURE && ruleCode.equals(f.ruleCode()));
        if (crashed) {
            return new CaseResult(caseKey, name, source, false, "Quy tắc gặp lỗi khi kiểm tra (RULE_FAILURE).");
        }

        List<String> wanted = expected.stream()
                .map(e -> signature(e.kind(), e.severity()))
                .sorted()
                .toList();

        List<String> actual = report.findings().stream()
                .filter(f -> ruleCode.equals(f.ruleCode()))
                .map(f -> signature(f.kind(), f.severity()))
                .sorted()
                .toList();

        if (wanted.equals(actual)) {
            return new CaseResult(caseKey, name, source, true, "");
        }
        return new CaseResult(caseKey, name, source, false, "Kết quả mong đợi: " + wanted + ", kết quả thực tế: " + actual);
    }

    private static String signature(FindingKind kind, Severity severity) {
        return kind.name() + "/" + severity.name();
    }
}
