package vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.out.golden;

import static org.junit.jupiter.api.Assertions.*;
import static vn.edu.hcmut.smartpc.modules.pcbuilder.support.PcBuilderTestSupport.NOW;
import static vn.edu.hcmut.smartpc.modules.pcbuilder.support.PcBuilderTestSupport.id;

import com.fasterxml.jackson.databind.json.JsonMapper;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Collections;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.out.engine.CandidateRuleEvaluatorAdapter;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.port.out.GoldenCaseSourcePort;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.port.out.RuleTestCaseRepository;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.service.RuleTestSuite;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.engine.CompatibilityEngine;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.RuleConfig;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.RuleTestCase;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.RuleTestReport;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.RuleTypeRegistry;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.ExpectedFinding;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.FindingKind;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.Severity;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.builtin.PsuWattageRule;

class GoldenCaseSourceAdapterTest {
    private final GoldenCaseSourceAdapter source = new GoldenCaseSourceAdapter(JsonMapper.builder().build());

    @Test
    void runtimeHonorsThe30PercentMarginInThePsuGoldenCases() {
        RuleConfig config = psuConfig();
        RuleTestReport report = suite(source, List.of()).run(config, List.of(config));
        assertEquals(5, report.total());
        assertTrue(report.allPassed(), () -> report.failedCases().toString());
    }

    @ParameterizedTest
    @CsvSource({"15,false", "99,true"})
    void caseOverridesStayLocalAndDatabaseCasesUseCandidateParameters(long margin, boolean expectsViolation) {
        RuleConfig config = psuConfig().withParameters(Map.of("safetyMarginPercent", margin), NOW);
        var payload = source.goldenCasesOf(config.ruleCode()).get(1).payload(); // 650 W PSU, 540 W load.
        List<ExpectedFinding> expected = expectsViolation
                ? List.of(new ExpectedFinding(FindingKind.RULE_VIOLATION, Severity.BLOCKING)) : List.of();
        var databaseCase = RuleTestCase.create(id(50), config.id(), "Configured margin", null, payload, expected, NOW);
        var report = suite(source, List.of(databaseCase)).run(config, List.of(config));
        assertEquals(6, report.total());
        assertTrue(report.allPassed(), () -> report.failedCases().toString());
        assertEquals(margin, config.parameters().get("safetyMarginPercent"));
    }

    @Test
    void canonicalGoldenResourceHasOnlyOneClasspathCopy() throws Exception {
        var resources = Collections.list(getClass().getClassLoader()
                .getResources("compatibility/golden/PSU_WATTAGE.json"));
        assertEquals(1, resources.size(), () -> "Duplicate golden resources: " + resources);
        assertFalse(resources.get(0).toString().contains("test-classes"));
    }

    @Test
    void fractionalCaseParametersAreRejectedInsteadOfTruncated() {
        String data = fixture().replace("\"tag\":\"NORMAL\"", "\"tag\":\"NORMAL\",\"parameters\":{\"safetyMarginPercent\":30.5}");
        withResource(data, () -> assertThrows(RuntimeException.class, () -> source.goldenCasesOf("PSU_WATTAGE")));
    }

    @Test
    void unknownCaseParametersFailTheSuite() {
        String data = fixture().replace("\"tag\":\"NORMAL\"", "\"tag\":\"NORMAL\",\"parameters\":{\"typo\":30}");
        withResource(data, () -> {
            RuleConfig config = psuConfig();
            var report = suite(source, List.of()).run(config, List.of(config));
            assertFalse(report.allPassed());
            return report;
        });
    }

    @Test
    void missingGoldenFileIsAnError() {
        assertThrows(RuntimeException.class, () -> source.goldenCasesOf("DOES_NOT_EXIST"));
    }

    @Test
    void brokenJsonIsAnError() {
        withResource("{invalid", () -> assertThrows(RuntimeException.class,
                () -> source.goldenCasesOf("PSU_WATTAGE")));
    }

    @Test
    void emptyGoldenSuiteIsAnError() {
        withResource("{\"ruleCode\":\"PSU_WATTAGE\",\"cases\":[]}",
                () -> assertThrows(RuntimeException.class, () -> source.goldenCasesOf("PSU_WATTAGE")));
    }

    @Test
    void wrongRuleCodeIsAnError() {
        withResource(fixture().replace("PSU_WATTAGE", "MEMORY_TYPE"),
                () -> assertThrows(RuntimeException.class, () -> source.goldenCasesOf("PSU_WATTAGE")));
    }

    @Test
    void omittedExpectedFindingsAreNotAssumedToMeanPass() {
        withResource(fixture().replace(",\"expected\":[]", ""),
                () -> assertThrows(RuntimeException.class, () -> source.goldenCasesOf("PSU_WATTAGE")));
    }

    @Test
    void databaseCasesPassingCannotHideAnEmptyGoldenSuite() {
        RuleConfig config = psuConfig();
        var payload = source.goldenCasesOf(config.ruleCode()).get(0).payload();
        var databaseCase = RuleTestCase.create(id(50), config.id(), "DB passes", null, payload, List.of(), NOW);
        RuleTestReport report = suite(code -> List.of(), List.of(databaseCase)).run(config, List.of(config));
        assertFalse(report.allPassed());
        assertTrue(report.failedCases().stream().anyMatch(c -> c.source() == RuleTestReport.TestSource.GOLDEN));
    }

    static RuleConfig psuConfig() {
        var descriptor = new PsuWattageRule().descriptor();
        return RuleConfig.create(id(1), descriptor, descriptor.defaultSeverity(), true,
                Map.of(), descriptor.defaultMessageTemplate(), descriptor.defaultSuggestedAction(), NOW);
    }

    static RuleTestSuite suite(GoldenCaseSourcePort golden, List<RuleTestCase> databaseCases) {
        RuleTestCaseRepository repository = new RuleTestCaseRepository() {
            public List<RuleTestCase> findByRuleId(UUID ruleId) { return databaseCases; }
            public Optional<RuleTestCase> findByIdAndRuleId(UUID caseId, UUID ruleId) { return Optional.empty(); }
            public RuleTestCase save(RuleTestCase testCase) { throw new UnsupportedOperationException(); }
            public void delete(UUID caseId) { throw new UnsupportedOperationException(); }
        };
        var registry = new RuleTypeRegistry(List.of(new PsuWattageRule()));
        return new RuleTestSuite(repository, golden, new CandidateRuleEvaluatorAdapter(new CompatibilityEngine(), registry));
    }

    private static String fixture() {
        return """
                {"ruleCode":"PSU_WATTAGE","cases":[
                  {"name":"empty input","tag":"NORMAL","components":[],"expected":[]}
                ]}
                """;
    }

    private static <T> T withResource(String content, Supplier<T> action) {
        Thread thread = Thread.currentThread();
        ClassLoader original = thread.getContextClassLoader();
        try {
            thread.setContextClassLoader(new ClassLoader(original) {
                @Override public InputStream getResourceAsStream(String name) {
                    return new ByteArrayInputStream(content.getBytes(StandardCharsets.UTF_8));
                }
            });
            return action.get();
        } finally {
            thread.setContextClassLoader(original);
        }
    }
}
