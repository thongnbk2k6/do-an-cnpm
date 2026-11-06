package vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static vn.edu.hcmut.smartpc.modules.pcbuilder.support.PcBuilderTestSupport.NOW;
import static vn.edu.hcmut.smartpc.modules.pcbuilder.support.PcBuilderTestSupport.fixedClock;
import static vn.edu.hcmut.smartpc.modules.pcbuilder.support.PcBuilderTestSupport.id;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.port.in.RuleAdminCommands.NewTestCase;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.port.in.RuleAdminViews.RuleView;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.port.in.RuleAdminViews.TestCaseView;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.port.out.AuditPort;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.port.out.AuditPort.AuditEntry;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.port.out.CandidateRuleEvaluatorPort;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.port.out.GoldenCaseSourcePort;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.port.out.GoldenCaseSourcePort.GoldenCase;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.port.out.RuleConfigRepository;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.port.out.RuleSetCachePort;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.port.out.RuleTestCaseRepository;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.BuildSnapshot;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.CompatibilityReport;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.ComponentView;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.Finding;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.FindingKind;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.PowerSummary;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.ProductCategory;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.Severity;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.ExpectedFinding;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.RuleConfig;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.RuleErrorCode;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.RuleTestCase;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.RuleTestReport;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.error.DomainException;
import vn.edu.hcmut.smartpc.modules.pcbuilder.support.PcBuilderTestSupport.DirectUnitOfWork;
import vn.edu.hcmut.smartpc.modules.pcbuilder.support.PcBuilderTestSupport.SequentialIds;

/**
 * Kiểm cổng kiểm thử (UC-04 A2), quy tắc rule bắt buộc, cache reload sau commit và audit.
 * Engine giả: rule đang bật có tham số broken = 1 sẽ phát một finding RULE_VIOLATION/BLOCKING.
 */
class RuleAdminServiceTest {

    private static final UUID ACTOR = id(9001);
    private static final UUID PSU = id(101);
    private static final UUID COOLER = id(102);
    private static final Map<String, Long> BROKEN = Map.of("broken", 1L);
    private static final BuildSnapshot SNAPSHOT = new BuildSnapshot(
            List.of(new ComponentView(id(1), ProductCategory.CPU, Map.of("socket", "AM5"))));
    private static final PowerSummary NO_POWER = new PowerSummary(null, null, null);

    private final InMemoryRules rules = new InMemoryRules();
    private final InMemoryTestCases testCases = new InMemoryTestCases();
    private final ScriptedGolden golden = new ScriptedGolden();
    private final List<AuditEntry> audits = new ArrayList<>();
    private final AtomicInteger reloads = new AtomicInteger();
    private final RuleAdminService service;

    RuleAdminServiceTest() {
        CandidateRuleEvaluatorPort engine = (ruleSet, snapshot) -> {
            List<Finding> findings = new ArrayList<>();
            for (RuleConfig rule : ruleSet) {
                if (rule.active() && rule.parameters().getOrDefault("broken", 0L) == 1L) {
                    findings.add(new Finding(FindingKind.RULE_VIOLATION, Severity.BLOCKING, rule.ruleCode(),
                            List.of(id(1)), "vi phạm giả lập", "thay linh kiện"));
                }
            }
            return new CompatibilityReport(findings, NO_POWER);
        };
        RuleTestSuite suite = new RuleTestSuite(testCases, golden, engine);
        RuleSetCachePort cache = new RuleSetCachePort() {
            @Override
            public vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.RuleSet current() {
                return vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.RuleSet.of(List.of(), 0L);
            }

            @Override
            public void refresh() {
                reloads.incrementAndGet();
            }

            @Override
            public boolean ready() {
                return true;
            }
        };
        AuditPort audit = audits::add;
        service = new RuleAdminService(rules, testCases, suite, cache, audit, new DirectUnitOfWork(),
                fixedClock(), new SequentialIds());
        rules.save(rule(PSU, "PSU_WATTAGE", true, true, Map.of()));
        rules.save(rule(COOLER, "COOLER_TDP", false, false, Map.of()));
    }

    private static RuleConfig rule(UUID id, String code, boolean mandatory, boolean active,
                                   Map<String, Long> parameters) {
        return new RuleConfig(id, code, "Rule " + code, null, null, null, Severity.BLOCKING, mandatory, active,
                parameters, 0L, NOW);
    }

    private void addSilentCase(UUID ruleId) {
        service.addTestCase(ACTOR, ruleId, new NewTestCase("im lặng", null, SNAPSHOT, List.of()));
    }

    private void addViolationCase(UUID ruleId) {
        service.addTestCase(ACTOR, ruleId, new NewTestCase("phải vi phạm", null, SNAPSHOT,
                List.of(new ExpectedFinding(FindingKind.RULE_VIOLATION, Severity.BLOCKING))));
    }

    private List<String> actions() {
        return audits.stream().map(AuditEntry::action).toList();
    }

    private RuleConfig stored(UUID ruleId) {
        return rules.findById(ruleId).orElseThrow();
    }

    @Test
    void enablingRuleWithPassingTestsActivatesAndReloadsCacheOnce() {
        addSilentCase(COOLER);
        golden.cases = List.of(new GoldenCase("golden passes", SNAPSHOT, List.of()));

        RuleView view = service.changeStatus(ACTOR, COOLER, true);

        assertTrue(view.active());
        assertEquals(1, reloads.get());
        assertEquals(List.of("RULE_TEST_CASE_ADDED", "RULE_STATUS_CHANGED"), actions());
    }

    @Test
    void enablingRuleFailsWhenDatabaseCaseFailsAndNothingChanges() {
        rules.save(rule(COOLER, "COOLER_TDP", false, false, BROKEN));
        addSilentCase(COOLER);
        golden.cases = List.of(new GoldenCase("golden passes", SNAPSHOT,
                List.of(new ExpectedFinding(FindingKind.RULE_VIOLATION, Severity.BLOCKING))));

        DomainException ex = assertThrows(DomainException.class, () -> service.changeStatus(ACTOR, COOLER, true));

        assertEquals(RuleErrorCode.RULE_TESTS_FAILING, ex.code());
        assertEquals(1, ex.fieldIssues().size());
        assertFalse(stored(COOLER).active());
        assertEquals(0, reloads.get());
        assertEquals(List.of("RULE_TEST_CASE_ADDED"), actions());
    }

    @Test
    void enablingRuleWithoutAnyTestCaseIsRefused() {
        DomainException ex = assertThrows(DomainException.class, () -> service.changeStatus(ACTOR, COOLER, true));

        assertEquals(RuleErrorCode.RULE_TESTS_FAILING, ex.code());
        assertTrue(ex.fieldIssues().stream().anyMatch(issue -> issue.message().contains("golden")));
        assertFalse(stored(COOLER).active());
    }

    @Test
    void passingDatabaseCasesCannotEnableARuleWhenGoldenLoadingFails() {
        addSilentCase(COOLER);
        golden.failure = new IllegalStateException("Missing golden resource");
        DomainException ex = assertThrows(DomainException.class, () -> service.changeStatus(ACTOR, COOLER, true));
        assertEquals(RuleErrorCode.RULE_TESTS_FAILING, ex.code());
        assertFalse(stored(COOLER).active());
        assertEquals(0, reloads.get());
        assertEquals(List.of("RULE_TEST_CASE_ADDED"), actions());
    }

    @Test
    void activeRuleParametersCannotChangeWhenGoldenLoadingFails() {
        addSilentCase(PSU);
        golden.failure = new IllegalStateException("Broken golden JSON");
        DomainException ex = assertThrows(DomainException.class,
                () -> service.updateParameters(ACTOR, PSU, Map.of("gain", 1L)));
        assertEquals(RuleErrorCode.RULE_TESTS_FAILING, ex.code());
        assertTrue(stored(PSU).parameters().asMap().isEmpty());
        assertEquals(0, reloads.get());
        assertEquals(List.of("RULE_TEST_CASE_ADDED"), actions());
    }

    @Test
    void goldenCaseAlsoGatesActivation() {
        golden.cases = List.of(new GoldenCase("golden-vi-pham", SNAPSHOT,
                List.of(new ExpectedFinding(FindingKind.RULE_VIOLATION, Severity.BLOCKING))));

        DomainException ex = assertThrows(DomainException.class, () -> service.changeStatus(ACTOR, COOLER, true));

        assertEquals(RuleErrorCode.RULE_TESTS_FAILING, ex.code());
        assertTrue(ex.fieldIssues().get(0).message().startsWith("golden-vi-pham"));
        assertFalse(stored(COOLER).active());
    }

    @Test
    void mandatoryRuleCannotBeDisabled() {
        DomainException ex = assertThrows(DomainException.class, () -> service.changeStatus(ACTOR, PSU, false));

        assertEquals(RuleErrorCode.RULE_MANDATORY_CANNOT_DISABLE, ex.code());
        assertTrue(stored(PSU).active());
        assertEquals(0, reloads.get());
    }

    @Test
    void optionalActiveRuleCanBeDisabledWithAuditAndReload() {
        rules.save(rule(COOLER, "COOLER_TDP", false, true, Map.of()));

        RuleView view = service.changeStatus(ACTOR, COOLER, false);

        assertFalse(view.active());
        assertEquals(1, reloads.get());
        assertEquals(List.of("RULE_STATUS_CHANGED"), actions());
    }

    @Test
    void changingParametersOfActiveRuleRequiresPassingSuite() {
        rules.save(rule(COOLER, "COOLER_TDP", false, true, Map.of()));
        addSilentCase(COOLER);

        DomainException ex = assertThrows(DomainException.class,
                () -> service.updateParameters(ACTOR, COOLER, BROKEN));

        assertEquals(RuleErrorCode.RULE_TESTS_FAILING, ex.code());
        assertEquals(Map.of(), stored(COOLER).parameters().asMap());
        assertEquals(0, reloads.get());
    }

    @Test
    void changingParametersOfInactiveRuleSkipsTheGate() {
        RuleView view = service.updateParameters(ACTOR, COOLER, Map.of("safety_margin_percent", 15L));

        assertEquals(15L, view.parameters().get("safety_margin_percent"));
        assertEquals(1, reloads.get());
    }

    @Test
    void outOfRangeParameterIsRejectedBeforeAnyWrite() {
        DomainException ex = assertThrows(DomainException.class,
                () -> service.updateParameters(ACTOR, COOLER, Map.of("gain", 200_000L)));

        assertEquals(RuleErrorCode.RULE_PARAMETERS_INVALID, ex.code());
        assertEquals(0, reloads.get());
        assertTrue(audits.isEmpty());
    }

    @Test
    void runReportsDatabaseAndGoldenCasesWithoutWriting() {
        rules.save(rule(COOLER, "COOLER_TDP", false, false, BROKEN));
        addViolationCase(COOLER);
        addSilentCase(COOLER);
        golden.cases = List.of(new GoldenCase("g", SNAPSHOT,
                List.of(new ExpectedFinding(FindingKind.RULE_VIOLATION, Severity.BLOCKING))));
        int auditsBefore = audits.size();

        RuleTestReport report = service.run(COOLER);

        assertEquals(3, report.total());
        assertEquals(2, report.passedCount());
        assertEquals(1, report.failedCount());
        assertFalse(report.allPassed());
        assertFalse(stored(COOLER).active());
        assertEquals(auditsBefore, audits.size());
    }

    @Test
    void addingAndDeletingTestCaseIsAuditedAndMissingCaseIsReported() {
        TestCaseView created = service.addTestCase(ACTOR, COOLER,
                new NewTestCase("  tên có khoảng trống  ", null, SNAPSHOT, List.of()));

        assertEquals("tên có khoảng trống", created.name());
        assertEquals(1, service.get(COOLER).testCases().size());

        service.deleteTestCase(ACTOR, COOLER, created.id());

        assertTrue(service.get(COOLER).testCases().isEmpty());
        DomainException ex = assertThrows(DomainException.class,
                () -> service.deleteTestCase(ACTOR, COOLER, created.id()));
        assertEquals(RuleErrorCode.RULE_TEST_CASE_NOT_FOUND, ex.code());
        assertEquals(List.of("RULE_TEST_CASE_ADDED", "RULE_TEST_CASE_DELETED"), actions());
    }

    @Test
    void unknownRuleIsNotFound() {
        DomainException ex = assertThrows(DomainException.class, () -> service.get(id(999)));

        assertEquals(RuleErrorCode.RULE_NOT_FOUND, ex.code());
    }

    /** Kho rule trong bộ nhớ. */
    private static final class InMemoryRules implements RuleConfigRepository {

        private final Map<UUID, RuleConfig> store = new LinkedHashMap<>();

        @Override
        public List<RuleConfig> findAll() {
            return List.copyOf(store.values());
        }

        @Override
        public Optional<RuleConfig> findById(UUID ruleId) {
            return Optional.ofNullable(store.get(ruleId));
        }

        @Override
        public Optional<RuleConfig> findByRuleCode(String ruleCode) {
            return store.values().stream().filter(r -> r.ruleCode().equals(ruleCode)).findFirst();
        }

        @Override
        public RuleConfig save(RuleConfig rule) {
            store.put(rule.id(), rule);
            return rule;
        }
    }

    /** Kho test case trong bộ nhớ. */
    private static final class InMemoryTestCases implements RuleTestCaseRepository {

        private final Map<UUID, RuleTestCase> store = new LinkedHashMap<>();

        @Override
        public List<RuleTestCase> findByRuleId(UUID ruleId) {
            return store.values().stream().filter(tc -> tc.ruleId().equals(ruleId)).toList();
        }

        @Override
        public Optional<RuleTestCase> findByIdAndRuleId(UUID testCaseId, UUID ruleId) {
            return Optional.ofNullable(store.get(testCaseId)).filter(tc -> tc.ruleId().equals(ruleId));
        }

        @Override
        public RuleTestCase save(RuleTestCase testCase) {
            store.put(testCase.id(), testCase);
            return testCase;
        }

        @Override
        public void delete(UUID testCaseId) {
            store.remove(testCaseId);
        }
    }

    /** Golden case có thể đặt theo từng test. */
    private static final class ScriptedGolden implements GoldenCaseSourcePort {

        private List<GoldenCase> cases = List.of();
        private RuntimeException failure;

        @Override
        public List<GoldenCase> goldenCasesOf(String ruleCode) {
            if (failure != null) {
                throw failure;
            }
            return cases;
        }
    }
}
