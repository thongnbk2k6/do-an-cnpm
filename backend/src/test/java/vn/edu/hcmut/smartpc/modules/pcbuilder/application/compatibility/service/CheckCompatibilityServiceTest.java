package vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.port.out.RuleSetCachePort;
import vn.edu.hcmut.smartpc.modules.pcbuilder.compatibility.support.CompatibilityFixtures;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.engine.CompatibilityEngine;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.BuildSnapshot;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.ActiveRule;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.RuleSet;

class CheckCompatibilityServiceTest {

    @Test
    void checksBuildUsingTheCurrentRuleSnapshot() {
        List<ActiveRule> activeRules = CompatibilityFixtures.rules().stream()
                .map(rule -> new ActiveRule(rule, CompatibilityFixtures.configs().stream()
                        .filter(config -> config.ruleCode().equals(rule.ruleCode()))
                        .findFirst().orElseThrow()))
                .toList();
        RuleSet snapshot = RuleSet.of(activeRules, 3L);
        RuleSetCachePort cache = new RuleSetCachePort() {
            @Override
            public RuleSet current() {
                return snapshot;
            }

            @Override
            public void refresh() {
                throw new UnsupportedOperationException();
            }

            @Override
            public boolean ready() {
                return true;
            }
        };
        CheckCompatibilityService service = new CheckCompatibilityService(cache, new CompatibilityEngine());

        var report = service.check(new BuildSnapshot(List.of()));

        assertThat(report.findings()).isEmpty();
    }
}
