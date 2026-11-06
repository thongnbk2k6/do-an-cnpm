package vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule;

import java.util.List;
import java.util.Objects;

/**
 * Kết quả chạy bộ kiểm thử của một rule (API-61, UC-04 A2), gồm test case trong CSDL và golden case.
 * allPassed = true khi có ít nhất một case và không case nào thất bại. Không có case nào thì không tính là PASS.
 */
public record RuleTestReport(String ruleCode, List<CaseResult> cases) {

    public enum TestSource {
        DATABASE,
        GOLDEN
    }

    public record CaseResult(String caseKey, String name, TestSource source, boolean passed, String reason) {

        public CaseResult {
            Objects.requireNonNull(caseKey, "caseKey");
            Objects.requireNonNull(name, "name");
            Objects.requireNonNull(source, "source");
            reason = reason == null ? "" : reason;
        }
    }

    public RuleTestReport {
        Objects.requireNonNull(ruleCode, "ruleCode");
        cases = List.copyOf(cases);
    }

    public int total() {
        return cases.size();
    }

    public int passedCount() {
        return (int) cases.stream().filter(CaseResult::passed).count();
    }

    public int failedCount() {
        return total() - passedCount();
    }

    public boolean allPassed() {
        return !cases.isEmpty() && failedCount() == 0;
    }

    public List<CaseResult> failedCases() {
        return cases.stream().filter(c -> !c.passed()).toList();
    }

    public List<CaseResult> failures() {
        return failedCases();
    }
}
