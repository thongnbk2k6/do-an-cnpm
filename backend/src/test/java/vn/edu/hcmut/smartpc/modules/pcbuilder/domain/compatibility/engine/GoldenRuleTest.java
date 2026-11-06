package vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.DynamicTest.dynamicTest;

import com.fasterxml.jackson.databind.json.JsonMapper;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;
import vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.out.engine.CandidateRuleEvaluatorAdapter;
import vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.out.golden.GoldenCaseSourceAdapter;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.port.out.GoldenCaseSourcePort.Tag;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.port.out.RuleTestCaseRepository;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.service.RuleTestSuite;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.RuleConfig;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.RuleTestCase;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.RuleTypeRegistry;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.builtin.StandardRules;

/** CI exercises the same resources, loader and execution path as the runtime rule gate. */
class GoldenRulesTest {
    private final GoldenCaseSourceAdapter golden = new GoldenCaseSourceAdapter(JsonMapper.builder().build());
    private final List<RuleConfig> configs = StandardRules.all().stream().map(rule -> {
        var type = rule.descriptor();
        return RuleConfig.create(UUID.nameUUIDFromBytes(rule.ruleCode().getBytes(StandardCharsets.UTF_8)),
                type, type.defaultSeverity(), true, Map.of(), type.defaultMessageTemplate(),
                type.defaultSuggestedAction(), Instant.EPOCH);
    }).toList();

    @TestFactory
    Stream<DynamicTest> everyStandardRuleHasAGoldenSuiteThatPasses() {
        RuleTestCaseRepository database = new RuleTestCaseRepository() {
            public List<RuleTestCase> findByRuleId(UUID ruleId) { return List.of(); }
            public Optional<RuleTestCase> findByIdAndRuleId(UUID caseId, UUID ruleId) { return Optional.empty(); }
            public RuleTestCase save(RuleTestCase value) { throw new UnsupportedOperationException(); }
            public void delete(UUID caseId) { throw new UnsupportedOperationException(); }
        };
        var evaluator = new CandidateRuleEvaluatorAdapter(new CompatibilityEngine(), new RuleTypeRegistry(StandardRules.all()));
        RuleTestSuite suite = new RuleTestSuite(database, golden, evaluator);
        return configs.stream().map(config -> dynamicTest(config.ruleCode(), () -> {
            var cases = golden.goldenCasesOf(config.ruleCode());
            var tags = cases.stream().map(c -> c.tag()).collect(Collectors.toSet());
            assertTrue(tags.containsAll(EnumSet.allOf(Tag.class)),
                    () -> config.ruleCode() + " must cover NORMAL, EDGE, FAILURE and MISSING_DATA; found " + tags);
            var report = suite.run(config, configs);
            assertEquals(cases.size(), report.total());
            assertTrue(report.allPassed(), () -> report.failedCases().toString());
        }));
    }
}
