package vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;

public final class RuleTypeRegistry {
    
    private final Map<String, CompatibilityRule> rules;

    public RuleTypeRegistry(List<CompatibilityRule> candidates) {
        Objects.requireNonNull(candidates, "candidates");

        Map<String, CompatibilityRule> map = new TreeMap<>();
        for (CompatibilityRule rule : candidates) {
            if (map.putIfAbsent(rule.ruleCode(), rule) != null) {
                throw new IllegalStateException("Duplicate ruleCode in registry: " + rule.ruleCode());
            }
        }
        this.rules = Collections.unmodifiableMap(map);
    }

    public Optional<CompatibilityRule> find(String ruleCode) {
        return Optional.ofNullable(rules.get(ruleCode));
    }

    public List<RuleTypeDescriptor> descriptors() {
        return rules.values().stream().map(r -> r.descriptor()).toList();
    }

    public Set<String> codes() {
        return rules.keySet();
    }
}
