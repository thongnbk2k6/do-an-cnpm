package vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.engine;

import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.CompatibilityRule;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.builtin.StandardRules;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;
import com.fasterxml.jackson.databind.json.JsonMapper;

import java.io.InputStream;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.DynamicTest.dynamicTest;

/**
 * Chạy từng tệp golden cho rule tương ứng; mỗi rule có một dynamic test để lỗi
 * chỉ rõ rule gặp vấn đề.
 *
 * <p>
 * Dùng Jackson 2 theo phiên bản Spring Boot của repo. Bộ nạp hiện chỉ dùng
 * trong test.
 */
class GoldenRulesTest {

    private static final JsonMapper MAPPER = JsonMapper.builder().build();

    /** Cấu trúc của một tệp golden: rule tương ứng và các kịch bản kiểm thử. */
    record GoldenSuite(String ruleCode, List<GoldenCase> cases) {
    }

    @TestFactory
    Stream<DynamicTest> everyStandardRuleHasAGoldenSuiteThatPasses() {
        return StandardRules.all().stream()
                .map(rule -> dynamicTest(rule.ruleCode(), () -> checkSuite(rule)));
    }

    private static void checkSuite(CompatibilityRule rule) throws Exception {
        GoldenSuite suite = load(rule.ruleCode());
        assertEquals(rule.ruleCode(), suite.ruleCode(), "ruleCode in the file must match the rule");

        Set<GoldenCase.Tag> tags = suite.cases().stream()
                .map(g -> g.tag())
                .collect(Collectors.toSet());
        assertTrue(tags.containsAll(EnumSet.allOf(GoldenCase.Tag.class)),
                () -> rule.ruleCode() + " must cover NORMAL, EDGE, FAILURE and MISSING_DATA; found " + tags);

        RuleTestRunner.TestRunResult result = RuleTestRunner.run(
                rule, rule.descriptor(), rule.descriptor().defaultSeverity(), null, suite.cases());
        assertTrue(result.passed(), () -> describeFailures(rule.ruleCode(), result));
    }

    private static GoldenSuite load(String ruleCode) throws Exception {
        String path = "compatibility/golden/" + ruleCode + ".json";
        try (InputStream in = GoldenRulesTest.class.getClassLoader().getResourceAsStream(path)) {
            assertNotNull(in, "missing golden file on the test classpath: " + path);
            return MAPPER.readValue(in, GoldenSuite.class);
        }
    }

    private static String describeFailures(String ruleCode, RuleTestRunner.TestRunResult result) {
        StringBuilder sb = new StringBuilder(ruleCode).append(" has failing cases:");
        for (RuleTestRunner.CaseOutcome outcome : result.outcomes()) {
            if (!outcome.passed()) {
                sb.append("\n  - ").append(outcome.name())
                        .append(": expected ").append(outcome.expected())
                        .append(", actual ").append(outcome.actual());
            }
        }
        return sb.toString();
    }
}
