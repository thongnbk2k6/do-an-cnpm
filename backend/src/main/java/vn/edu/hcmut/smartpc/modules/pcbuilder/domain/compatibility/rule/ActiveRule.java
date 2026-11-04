package vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule;

import java.util.Objects;

public record ActiveRule(
    CompatibilityRule rule,
    RuleConfig config
) {

    public ActiveRule {
        Objects.requireNonNull(rule, "rule");
        Objects.requireNonNull(config, "config");
        if (!config.active()) {
            throw new IllegalArgumentException("Inactive rule cannot be placed in an active set: " + config.ruleCode());
        }
        if (!rule.ruleCode().equals(config.ruleCode())) {
            throw new IllegalArgumentException("Rule code mismatch: " + rule.ruleCode() + " vs " + config.ruleCode());
        }
    }
}
