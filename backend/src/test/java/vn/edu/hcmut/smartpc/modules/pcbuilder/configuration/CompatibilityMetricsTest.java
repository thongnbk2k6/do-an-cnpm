package vn.edu.hcmut.smartpc.modules.pcbuilder.configuration;

import static org.assertj.core.api.Assertions.assertThat;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.port.out.RuleSetCachePort;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.engine.CompatibilityEngine;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.*;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.*;

class CompatibilityMetricsTest {
    @Test
    void countsRuleExecutionFailuresWithoutCountingNormalIncompatibility() {
        CompatibilityRule rule = new CompatibilityRule() {
            public Set<String> usedSpecKeys() { return Set.of(); }

            public RuleTypeDescriptor descriptor() {
                return new RuleTypeDescriptor("TEST_FAILURE", "Test rule", "Test rule", Severity.BLOCKING,
                        false, Set.of(), List.of(), "Incompatible components", "Choose another component");
            }

            public List<RuleResult> evaluate(BuildSnapshot snapshot, RuleParameters parameters) {
                if (snapshot.components().isEmpty()) {
                    return List.of(RuleResult.violation(List.of(), Map.of()));
                }
                throw new IllegalStateException("Simulated rule failure");
            }
        };
        var type = rule.descriptor();
        RuleConfig config = RuleConfig.create(UUID.randomUUID(), type, type.defaultSeverity(), true, Map.of(),
                type.defaultMessageTemplate(), type.defaultSuggestedAction(), Instant.EPOCH);
        RuleSet rules = RuleSet.of(List.of(new ActiveRule(rule, config)), 1);
        RuleSetCachePort cache = new RuleSetCachePort() {
            public RuleSet current() { return rules; }
            public void refresh() { throw new UnsupportedOperationException(); }
            public boolean ready() { return true; }
        };
        var registry = new SimpleMeterRegistry();
        try {
            var checks = new CompatibilityConfiguration().checkCompatibilityUseCase(cache, new CompatibilityEngine(), registry);
            assertThat(checks.check(new BuildSnapshot(List.of())).hasBlocking()).isTrue();
            var counter = registry.find("pcbuilder.compatibility.rule.failures").counter();
            assertThat(counter).isNotNull();
            assertThat(counter.count()).isZero();
            var snapshot = new BuildSnapshot(List.of(new ComponentView(UUID.randomUUID(), ProductCategory.CASE,
                    "Test case", 1, Map.of())));
            assertThat(checks.check(snapshot).hasRuleFailure()).isTrue();
            assertThat(counter.count()).isEqualTo(1);
            checks.check(snapshot);
            assertThat(counter.count()).isEqualTo(2);
        } finally {
            registry.close();
        }
    }
}
