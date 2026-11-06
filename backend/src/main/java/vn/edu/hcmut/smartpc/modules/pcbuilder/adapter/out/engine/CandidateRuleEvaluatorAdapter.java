package vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.out.engine;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import org.springframework.stereotype.Component;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.port.out.CandidateRuleEvaluatorPort;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.engine.CompatibilityEngine;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.BuildSnapshot;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.CompatibilityReport;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.ActiveRule;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.CompatibilityRule;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.RuleConfig;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.RuleSet;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.RuleTypeRegistry;

/**
 * Adapter thực thi kiểm tra tương thích cho danh sách rule ứng viên (không dùng cache).
 */
@Component
public class CandidateRuleEvaluatorAdapter implements CandidateRuleEvaluatorPort {

    private final CompatibilityEngine engine;
    private final RuleTypeRegistry registry;

    public CandidateRuleEvaluatorAdapter(CompatibilityEngine engine, RuleTypeRegistry registry) {
        this.engine = Objects.requireNonNull(engine, "engine");
        this.registry = Objects.requireNonNull(registry, "registry");
    }

    @Override
    public CompatibilityReport evaluate(List<RuleConfig> rules, BuildSnapshot snapshot) {
        Objects.requireNonNull(rules, "rules");
        Objects.requireNonNull(snapshot, "snapshot");

        List<ActiveRule> activeRules = new ArrayList<>();
        for (RuleConfig config : rules) {
            if (config.active()) {
                CompatibilityRule rule = registry.find(config.ruleCode())
                        .orElseThrow(() -> new IllegalStateException("Unknown ruleCode: " + config.ruleCode()));
                activeRules.add(new ActiveRule(rule, config));
            }
        }
        return engine.evaluate(snapshot, RuleSet.of(activeRules, 0L));
    }
}
