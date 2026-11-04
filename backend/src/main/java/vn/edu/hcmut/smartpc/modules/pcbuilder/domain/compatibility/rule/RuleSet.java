package vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class RuleSet {
    
    private final List<ActiveRule> rules;
    private final Map<String, ActiveRule> byCode;
    private final long generation;

    private RuleSet(List<ActiveRule> rules, Map<String, ActiveRule> byCode, long generation) {
        this.rules = List.copyOf(rules);
        this.byCode = Collections.unmodifiableMap(new LinkedHashMap<>(byCode));
        this.generation = generation;
    }

    public static RuleSet of(List<ActiveRule> rules, long generation) {
        if (generation < 0 ) {
            throw new IllegalArgumentException("generation must not be negative");
        }
        Map<String, ActiveRule> byCode = new LinkedHashMap<>();
        for (ActiveRule active : rules) {
            String code = active.config().ruleCode();
            if (byCode.putIfAbsent(code, active) != null) {
                throw new IllegalArgumentException("Duplicate active rule: " + code);
            }
        }
        return new RuleSet(rules, byCode, generation);
    }

    public List<ActiveRule> rules() {
        return rules;
    }

    public Optional<ActiveRule> find(String ruleCode) {
        return Optional.ofNullable(byCode.get(ruleCode));
    }

    public long generation() {
        return generation;
    }
}
