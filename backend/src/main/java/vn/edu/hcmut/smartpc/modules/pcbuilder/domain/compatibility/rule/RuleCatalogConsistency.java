package vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/** Kiểm tra bộ cấu hình trong kho có khớp với các rule được đăng ký trong mã nguồn hay không. */
public final class RuleCatalogConsistency {

    private RuleCatalogConsistency() {
    }

    /** Trả về danh sách sai lệch đã sắp xếp; danh sách rỗng nghĩa là hợp lệ. */
    public static List<String> violations(Collection<RuleConfig> configs, RuleTypeRegistry registry) {
        Objects.requireNonNull(configs, "configs");
        Objects.requireNonNull(registry, "registry");

        List<String> violations = new ArrayList<>();
        Set<String> configuredCodes = new HashSet<>();
        for (RuleConfig config : configs) {
            String code = config.ruleCode();
            if (!configuredCodes.add(code)) {
                violations.add("Duplicate configuration for rule " + code);
            }
            if (registry.find(code).isEmpty()) {
                violations.add("No implementation is registered for rule " + code);
            } else {
                CompatibilityRule rule = registry.find(code).orElseThrow();
                Set<String> categorizedKeys = rule.usedSpecKeysByCategory().values().stream()
                        .flatMap(Set::stream)
                        .collect(Collectors.toSet());
                if (!categorizedKeys.equals(rule.usedSpecKeys())) {
                    violations.add("Spec-key categories do not match the declared keys for rule " + code);
                }
            }
            if (config.type().mandatory() && !config.active()) {
                violations.add("Mandatory rule is disabled: " + code);
            }
        }

        for (String code : registry.codes()) {
            if (!configuredCodes.contains(code)) {
                violations.add("Missing configuration for rule " + code);
            }
        }

        violations.sort(String::compareTo);
        return List.copyOf(violations);
    }
}
