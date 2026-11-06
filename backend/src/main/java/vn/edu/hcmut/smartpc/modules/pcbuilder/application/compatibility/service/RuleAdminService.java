package vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.service;

import java.time.Clock;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Supplier;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.out.UnitOfWork;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.port.in.ManageRuleUseCase;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.port.in.RuleAdminCommands.NewTestCase;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.port.in.RuleAdminViews.RuleDetailView;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.port.in.RuleAdminViews.RuleSummaryView;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.port.in.RuleAdminViews.RuleView;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.port.in.RuleAdminViews.TestCaseView;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.port.in.RunRuleTestUseCase;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.port.out.AuditPort;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.port.out.AuditPort.AuditEntry;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.port.out.RuleConfigRepository;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.port.out.RuleSetCachePort;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.port.out.RuleTestCaseRepository;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.RuleConfig;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.RuleErrorCode;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.RuleTestCase;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.RuleTestReport;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.error.DomainException;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.error.FieldIssue;

/**
 * Dịch vụ quản trị rule tương thích (Phase 6, API-56..62).
 */
public class RuleAdminService implements ManageRuleUseCase, RunRuleTestUseCase {

    private final RuleConfigRepository rules;
    private final RuleTestCaseRepository testCases;
    private final RuleTestSuite suite;
    private final RuleSetCachePort cache;
    private final AuditPort audit;
    private final UnitOfWork unitOfWork;
    private final Clock clock;
    private final Supplier<UUID> newId;

    public RuleAdminService(RuleConfigRepository rules, RuleTestCaseRepository testCases,
                            RuleTestSuite suite, RuleSetCachePort cache, AuditPort audit,
                            UnitOfWork unitOfWork, Clock clock, Supplier<UUID> newId) {
        this.rules = Objects.requireNonNull(rules, "rules");
        this.testCases = Objects.requireNonNull(testCases, "testCases");
        this.suite = Objects.requireNonNull(suite, "suite");
        this.cache = Objects.requireNonNull(cache, "cache");
        this.audit = Objects.requireNonNull(audit, "audit");
        this.unitOfWork = Objects.requireNonNull(unitOfWork, "unitOfWork");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.newId = Objects.requireNonNull(newId, "newId");
    }

    @Override
    public List<RuleSummaryView> listRules() {
        return rules.findAll().stream()
                .sorted(Comparator.comparing(RuleConfig::ruleCode))
                .map(RuleAdminService::toSummary)
                .toList();
    }

    @Override
    public RuleDetailView getRule(UUID ruleId) {
        RuleConfig rule = requireRule(ruleId);
        List<TestCaseView> cases = testCases.findByRuleId(rule.id()).stream()
                .sorted(Comparator.comparing(RuleTestCase::createdAt))
                .map(RuleAdminService::toView)
                .toList();
        return new RuleDetailView(toView(rule), cases);
    }

    @Override
    public RuleView updateParameters(UUID actorId, UUID ruleId, Map<String, Long> parameters) {
        Objects.requireNonNull(actorId, "actorId");
        Instant now = clock.instant();
        return unitOfWork.execute(() -> {
            RuleConfig current = requireRule(ruleId);
            RuleConfig candidate = current.withParameters(parameters, now);
            if (candidate.active()) {
                requirePassing(candidate);
            }
            RuleConfig saved = rules.save(candidate);
            audit.append(new AuditEntry(actorId, "RULE_PARAMETERS_UPDATED", saved.ruleCode(),
                    "parameters=" + saved.parameters().asMap(), now));
            unitOfWork.afterCommit(cache::refresh);
            return toView(saved);
        });
    }

    @Override
    public RuleView changeStatus(UUID actorId, UUID ruleId, boolean active) {
        Objects.requireNonNull(actorId, "actorId");
        Instant now = clock.instant();
        return unitOfWork.execute(() -> {
            RuleConfig current = requireRule(ruleId);
            if (current.active() == active) {
                return toView(current);
            }
            RuleConfig candidate = current.withActive(active, now);
            if (candidate.active()) {
                requirePassing(candidate);
            }
            RuleConfig saved = rules.save(candidate);
            audit.append(new AuditEntry(actorId, "RULE_STATUS_CHANGED", saved.ruleCode(),
                    "active=" + saved.active(), now));
            unitOfWork.afterCommit(cache::refresh);
            return toView(saved);
        });
    }

    @Override
    public TestCaseView addTestCase(UUID actorId, UUID ruleId, NewTestCase command) {
        Objects.requireNonNull(actorId, "actorId");
        Objects.requireNonNull(command, "command");
        Instant now = clock.instant();
        return unitOfWork.execute(() -> {
            RuleConfig rule = requireRule(ruleId);
            RuleTestCase created = RuleTestCase.create(newId.get(), rule.id(), command.name(),
                    command.description(), command.payload(), command.expectedFindings(), now);
            RuleTestCase saved = testCases.save(created);
            audit.append(new AuditEntry(actorId, "RULE_TEST_CASE_ADDED", rule.ruleCode(),
                    "testCase=" + saved.id() + " name=" + saved.name(), now));
            return toView(saved);
        });
    }

    @Override
    public void deleteTestCase(UUID actorId, UUID ruleId, UUID testCaseId) {
        Objects.requireNonNull(actorId, "actorId");
        Objects.requireNonNull(testCaseId, "testCaseId");
        Instant now = clock.instant();
        unitOfWork.execute(() -> {
            RuleConfig rule = requireRule(ruleId);
            RuleTestCase existing = testCases.findByIdAndRuleId(testCaseId, ruleId)
                    .orElseThrow(() -> new DomainException(RuleErrorCode.RULE_TEST_CASE_NOT_FOUND,
                            "Không tìm thấy ca kiểm thử.", Map.of("ruleId", ruleId, "testCaseId", testCaseId)));
            testCases.delete(existing.id());
            audit.append(new AuditEntry(actorId, "RULE_TEST_CASE_DELETED", rule.ruleCode(),
                    "testCase=" + existing.id(), now));
        });
    }

    @Override
    public RuleTestReport run(UUID ruleId) {
        RuleConfig rule = requireRule(ruleId);
        return suite.run(rule, rules.findAll());
    }

    private void requirePassing(RuleConfig candidate) {
        List<RuleConfig> all = rules.findAll();
        RuleTestReport report = suite.run(candidate, all);
        if (report.allPassed()) {
            return;
        }
        List<FieldIssue> issues = report.failedCases().stream()
                .map(c -> new FieldIssue("testCases", c.name() + ": " + c.reason()))
                .toList();
        String message = report.total() == 0
                ? "Quy tắc chưa có ca kiểm thử để xác nhận tính đúng đắn; chưa thể bật hoặc thay đổi tham số."
                : "Bộ kiểm thử chưa đạt 100%; chưa thể bật quy tắc hoặc thay đổi tham số của quy tắc đang hoạt động.";
        throw new DomainException(RuleErrorCode.RULE_TESTS_FAILING, message,
                Map.of("ruleCode", candidate.ruleCode(), "passed", report.passedCount(), "total", report.total()),
                issues);
    }

    private RuleConfig requireRule(UUID ruleId) {
        Objects.requireNonNull(ruleId, "ruleId");
        return rules.findById(ruleId).orElseThrow(() -> new DomainException(RuleErrorCode.RULE_NOT_FOUND,
                "Không tìm thấy quy tắc.", Map.of("ruleId", ruleId)));
    }

    private static RuleSummaryView toSummary(RuleConfig rule) {
        return new RuleSummaryView(rule.id(), rule.ruleCode(), rule.name(), rule.defaultSeverity(),
                rule.mandatory(), rule.active(), rule.version(), rule.updatedAt());
    }

    private static RuleView toView(RuleConfig rule) {
        return new RuleView(rule.id(), rule.ruleCode(), rule.name(), rule.description(), rule.messageTemplate(),
                rule.suggestedAction(), rule.defaultSeverity(), rule.mandatory(), rule.active(), rule.parameters().asMap(),
                rule.version(), rule.updatedAt());
    }

    private static TestCaseView toView(RuleTestCase testCase) {
        return new TestCaseView(testCase.id(), testCase.name(), testCase.description(), testCase.payload(),
                testCase.expectedFindings(), testCase.createdAt());
    }
}
