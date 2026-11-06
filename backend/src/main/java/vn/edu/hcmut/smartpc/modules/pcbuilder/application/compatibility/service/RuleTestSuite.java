package vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.port.out.CandidateRuleEvaluatorPort;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.port.out.GoldenCaseSourcePort;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.port.out.GoldenCaseSourcePort.GoldenCase;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.port.out.RuleTestCaseRepository;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.BuildSnapshot;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.CompatibilityReport;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.ExpectedFinding;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.RuleConfig;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.RuleTestCase;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.RuleTestJudge;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.RuleTestReport;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.RuleTestReport.CaseResult;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.RuleTestReport.TestSource;

/**
 * Chạy bộ kiểm thử của một rule (plan Phase 6, UC-04 A2): test case trong CSDL và golden case.
 */
public class RuleTestSuite {

    private final RuleTestCaseRepository testCases;
    private final GoldenCaseSourcePort golden;
    private final CandidateRuleEvaluatorPort evaluator;

    public RuleTestSuite(RuleTestCaseRepository testCases, GoldenCaseSourcePort golden,
                         CandidateRuleEvaluatorPort evaluator) {
        this.testCases = Objects.requireNonNull(testCases, "testCases");
        this.golden = Objects.requireNonNull(golden, "golden");
        this.evaluator = Objects.requireNonNull(evaluator, "evaluator");
    }

    public RuleTestReport run(RuleConfig target, List<RuleConfig> allRules) {
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(allRules, "allRules");
        RuleConfig underTest = target.asActiveForTest();
        List<RuleConfig> ruleSet = new ArrayList<>();
        for (RuleConfig rule : allRules) {
            ruleSet.add(rule.id().equals(target.id()) ? underTest : rule);
        }
        List<CaseResult> results = new ArrayList<>();
        for (Probe probe : collectProbes(target, results)) {
            results.add(judge(probe, target.ruleCode(), ruleSet));
        }
        return new RuleTestReport(target.ruleCode(), results);
    }

    private List<Probe> collectProbes(RuleConfig target, List<CaseResult> results) {
        List<Probe> probes = new ArrayList<>();
        for (RuleTestCase testCase : testCases.findByRuleId(target.id())) {
            probes.add(new Probe(testCase.id().toString(), testCase.name(), TestSource.DATABASE,
                    testCase.payload(), testCase.expectedFindings(), Map.of()));
        }
        try {
            List<GoldenCase> goldenCases = golden.goldenCasesOf(target.ruleCode());
            if (goldenCases.isEmpty()) {
                throw new IllegalStateException("Bộ kiểm thử golden bắt buộc không có ca kiểm thử.");
            }
            for (int i = 0; i < goldenCases.size(); i++) {
                GoldenCase goldenCase = goldenCases.get(i);
                probes.add(new Probe("golden:" + target.ruleCode() + "#" + i, goldenCase.name(), TestSource.GOLDEN,
                        goldenCase.payload(), goldenCase.expectedFindings(), goldenCase.parameters()));
            }
        } catch (RuntimeException ex) {
            results.add(new CaseResult("golden:" + target.ruleCode() + ":load", "Bộ kiểm thử golden: " + target.ruleCode(),
                    TestSource.GOLDEN, false, "Không thể tải các ca kiểm thử golden bắt buộc: " + ex.getMessage()));
        }
        return probes;
    }

    private CaseResult judge(Probe probe, String ruleCode, List<RuleConfig> ruleSet) {
        CompatibilityReport report;
        try {
            report = evaluator.evaluate(withCaseParameters(ruleCode, ruleSet, probe.parameters()), probe.snapshot());
        } catch (RuntimeException ex) {
            return new CaseResult(probe.key(), probe.name(), probe.source(), false,
                    "Bộ kiểm tra tương thích gặp lỗi: " + ex.getMessage());
        }
        return RuleTestJudge.judge(probe.key(), probe.name(), probe.source(), ruleCode, probe.expected(), report);
    }

    private static List<RuleConfig> withCaseParameters(String ruleCode, List<RuleConfig> ruleSet,
                                                      Map<String, Long> overrides) {
        if (overrides.isEmpty()) {
            return ruleSet;
        }
        return ruleSet.stream().map(rule -> {
            if (!rule.ruleCode().equals(ruleCode)) {
                return rule;
            }
            Map<String, Object> parameters = new LinkedHashMap<>();
            rule.parameters().asMap().forEach(parameters::put);
            overrides.forEach(parameters::put);
            return RuleConfig.restore(rule.id(), rule.type(), rule.severity(), rule.active(), parameters,
                    rule.messageTemplate(), rule.suggestedAction(), rule.version(), rule.updatedAt());
        }).toList();
    }

    private record Probe(String key, String name, TestSource source, BuildSnapshot snapshot,
                         List<ExpectedFinding> expected, Map<String, Long> parameters) {
    }
}
