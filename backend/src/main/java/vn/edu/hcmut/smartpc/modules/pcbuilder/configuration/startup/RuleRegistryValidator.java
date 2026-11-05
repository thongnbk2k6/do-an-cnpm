package vn.edu.hcmut.smartpc.modules.pcbuilder.configuration.startup;

import java.util.List;
import java.util.Objects;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.port.out.RuleConfigRepository;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.RuleCatalogConsistency;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.RuleConfig;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.RuleTypeRegistry;

/** Kiểm tra cấu hình lưu trữ khớp với danh mục rule trong code trước khi ứng dụng nhận request. */
public final class RuleRegistryValidator {

    private final RuleConfigRepository repository;
    private final RuleTypeRegistry registry;

    public RuleRegistryValidator(RuleConfigRepository repository, RuleTypeRegistry registry) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.registry = Objects.requireNonNull(registry, "registry");
    }

    public List<RuleConfig> validate() {
        List<RuleConfig> configs = repository.findAll();
        List<String> violations = RuleCatalogConsistency.violations(configs, registry);
        if (!violations.isEmpty()) {
            throw new IllegalStateException(
                    "Startup blocked: rule configuration is inconsistent: " + String.join("; ", violations));
        }
        return configs;
    }
}
