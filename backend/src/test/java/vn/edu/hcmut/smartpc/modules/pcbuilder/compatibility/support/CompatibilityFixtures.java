package vn.edu.hcmut.smartpc.modules.pcbuilder.compatibility.support;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.CompatibilityRule;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.RuleConfig;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.RuleTypeRegistry;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.builtin.StandardRules;

public final class CompatibilityFixtures {

    private CompatibilityFixtures() {
    }

    public static List<CompatibilityRule> rules() {
        return StandardRules.all();
    }

    public static RuleTypeRegistry registry() {
        return new RuleTypeRegistry(rules());
    }

    public static List<RuleConfig> configs() {
        return rules().stream().map(rule -> {
            var descriptor = rule.descriptor();
            UUID id = UUID.nameUUIDFromBytes(descriptor.ruleCode().getBytes(StandardCharsets.UTF_8));
            return RuleConfig.restore(id, descriptor, descriptor.defaultSeverity(), true, Map.of(),
                    descriptor.defaultMessageTemplate(), descriptor.defaultSuggestedAction(), 0L, Instant.EPOCH);
        }).toList();
    }
}
