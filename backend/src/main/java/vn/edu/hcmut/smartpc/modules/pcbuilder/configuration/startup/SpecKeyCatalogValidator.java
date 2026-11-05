package vn.edu.hcmut.smartpc.modules.pcbuilder.configuration.startup;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.port.out.SpecCatalogPort;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.ProductCategory;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.CompatibilityRule;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.RuleConfig;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.RuleTypeRegistry;

/** Kiểm tra lúc khởi động các spec key mà rule bật đang sử dụng. */
public final class SpecKeyCatalogValidator {

    private static final Logger log = LoggerFactory.getLogger(SpecKeyCatalogValidator.class);

    private final RuleTypeRegistry registry;
    private final Optional<SpecCatalogPort> specCatalog;
    private final boolean strict;

    private volatile List<String> warnings = List.of();

    public SpecKeyCatalogValidator(RuleTypeRegistry registry,
                                   Optional<SpecCatalogPort> specCatalog,
                                   boolean strict) {
        this.registry = Objects.requireNonNull(registry, "registry");
        this.specCatalog = Objects.requireNonNull(specCatalog, "specCatalog");
        this.strict = strict;
    }

    public void validate(List<RuleConfig> configs) {
        Objects.requireNonNull(configs, "configs");
        List<String> problems = new ArrayList<>();
        if (specCatalog.isEmpty()) {
            problems.add("Catalog spec API is unavailable; rule spec keys were not checked");
        } else {
            Map<ProductCategory, Set<String>> definedKeys = loadDefinedKeys(specCatalog.orElseThrow(), problems);
            for (RuleConfig config : configs) {
                if (!config.active()) {
                    continue;
                }
                CompatibilityRule rule = registry.find(config.ruleCode()).orElse(null);
                if (rule == null) {
                    continue;
                }
                for (Map.Entry<ProductCategory, Set<String>> usage : rule.usedSpecKeysByCategory().entrySet()) {
                    Set<String> categoryKeys = definedKeys.getOrDefault(usage.getKey(), Set.of());
                    for (String key : usage.getValue()) {
                        if (!categoryKeys.contains(key)) {
                            problems.add(rule.ruleCode() + ": Catalog does not define spec key " + key
                                    + " for " + usage.getKey());
                        }
                    }
                }
            }
        }

        problems.sort(String::compareTo);
        warnings = List.copyOf(problems);
        if (problems.isEmpty()) {
            return;
        }
        if (strict) {
            throw new IllegalStateException(
                    "Startup blocked: Catalog spec keys do not match compatibility rules: "
                            + String.join("; ", problems));
        }
        warnings.forEach(warning -> log.warn("Compatibility spec-key warning: {}", warning));
    }

    public List<String> warnings() {
        return warnings;
    }

    private static Map<ProductCategory, Set<String>> loadDefinedKeys(
            SpecCatalogPort specCatalog, List<String> problems) {
        Map<ProductCategory, Set<String>> definedKeys = new EnumMap<>(ProductCategory.class);
        for (ProductCategory category : ProductCategory.values()) {
            try {
                definedKeys.put(category, Set.copyOf(specCatalog.definedKeys(category)));
            } catch (RuntimeException exception) {
                definedKeys.put(category, Set.of());
                problems.add("Catalog spec keys could not be loaded for " + category
                        + " (" + exception.getMessage() + ")");
            }
        }
        return Map.copyOf(definedKeys);
    }
}
