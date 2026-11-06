package vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static vn.edu.hcmut.smartpc.modules.pcbuilder.support.PcBuilderTestSupport.id;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.CompatibilityReport;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.Finding;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.FindingKind;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.PowerSummary;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.Severity;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.RuleTestReport.CaseResult;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.RuleTestReport.TestSource;

class RuleTestJudgeTest {

    private static final UUID PRODUCT = id(1);

    private static Finding finding(String ruleCode, FindingKind kind, Severity severity) {
        return new Finding(kind, severity, ruleCode, List.of(PRODUCT), "thông điệp", "hành động");
    }

    private static CompatibilityReport report(Finding... findings) {
        return new CompatibilityReport(List.of(findings), new PowerSummary(null, null, null));
    }

    private static CaseResult judge(String ruleCode, List<ExpectedFinding> expected, CompatibilityReport report) {
        return RuleTestJudge.judge("case-1", "Ca 1", TestSource.DATABASE, ruleCode, expected, report);
    }

    @Test
    void silentRulePassesWhenNothingIsExpectedAndNothingIsFound() {
        assertTrue(judge("MEMORY_TYPE", List.of(), report()).passed());
    }

    @Test
    void matchingFindingsPassRegardlessOfOrder() {
        List<ExpectedFinding> expected = List.of(
                new ExpectedFinding(FindingKind.RULE_VIOLATION, Severity.BLOCKING),
                new ExpectedFinding(FindingKind.MISSING_DATA, Severity.WARNING));
        CompatibilityReport actual = report(
                finding("PSU_WATTAGE", FindingKind.MISSING_DATA, Severity.WARNING),
                finding("PSU_WATTAGE", FindingKind.RULE_VIOLATION, Severity.BLOCKING));

        assertTrue(judge("PSU_WATTAGE", expected, actual).passed());
    }

    @Test
    void severityMismatchFailsWithReason() {
        CaseResult result = judge("PSU_WATTAGE",
                List.of(new ExpectedFinding(FindingKind.RULE_VIOLATION, Severity.WARNING)),
                report(finding("PSU_WATTAGE", FindingKind.RULE_VIOLATION, Severity.BLOCKING)));

        assertFalse(result.passed());
        assertTrue(result.reason().contains("RULE_VIOLATION/WARNING"));
    }

    @Test
    void numberOfOccurrencesMatters() {
        CaseResult result = judge("PSU_WATTAGE",
                List.of(new ExpectedFinding(FindingKind.RULE_VIOLATION, Severity.BLOCKING)),
                report(finding("PSU_WATTAGE", FindingKind.RULE_VIOLATION, Severity.BLOCKING),
                        finding("PSU_WATTAGE", FindingKind.RULE_VIOLATION, Severity.BLOCKING)));

        assertFalse(result.passed());
    }

    @Test
    void findingsOfOtherRulesAreIgnored() {
        CompatibilityReport actual = report(finding("CASE_FORM_FACTOR", FindingKind.RULE_VIOLATION, Severity.BLOCKING));

        assertTrue(judge("MEMORY_TYPE", List.of(), actual).passed());
    }

    @Test
    void ruleFailureAlwaysFailsEvenWhenExpectedToo() {
        CompatibilityReport actual = report(finding("MEMORY_TYPE", FindingKind.RULE_FAILURE, Severity.BLOCKING));

        CaseResult result = judge("MEMORY_TYPE",
                List.of(new ExpectedFinding(FindingKind.RULE_FAILURE, Severity.BLOCKING)), actual);

        assertFalse(result.passed());
        assertTrue(result.reason().contains("RULE_FAILURE"));
    }

    @Test
    void reportWithoutCasesIsNotPassing() {
        assertFalse(new RuleTestReport("MEMORY_TYPE", List.of()).allPassed());
    }

    @Test
    void reportCountsFailuresAndPassesOnlyWhenEveryCasePasses() {
        CaseResult ok = new CaseResult("a", "A", TestSource.DATABASE, true, "");
        CaseResult bad = new CaseResult("b", "B", TestSource.GOLDEN, false, "ly do");

        RuleTestReport mixed = new RuleTestReport("MEMORY_TYPE", List.of(ok, bad));

        assertFalse(mixed.allPassed());
        assertEquals(1, mixed.passedCount());
        assertEquals(1, mixed.failedCount());
        assertEquals(1, mixed.failures().size());
        assertTrue(new RuleTestReport("MEMORY_TYPE", List.of(ok)).allPassed());
    }
}
