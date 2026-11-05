package vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.out.health;

import java.util.Objects;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.port.out.RuleSetCachePort;
import vn.edu.hcmut.smartpc.modules.pcbuilder.configuration.startup.SpecKeyCatalogValidator;

/** Công bố trạng thái nạp rule và các cảnh báo tích hợp Catalog qua Actuator Health. */
public final class CompatibilityHealthIndicator implements HealthIndicator {

    private final RuleSetCachePort ruleSetCache;
    private final SpecKeyCatalogValidator specKeyValidator;

    public CompatibilityHealthIndicator(RuleSetCachePort ruleSetCache,
                                        SpecKeyCatalogValidator specKeyValidator) {
        this.ruleSetCache = Objects.requireNonNull(ruleSetCache, "ruleSetCache");
        this.specKeyValidator = Objects.requireNonNull(specKeyValidator, "specKeyValidator");
    }

    @Override
    public Health health() {
        Health.Builder builder = ruleSetCache.ready() ? Health.up() : Health.down();
        return builder.withDetail("specKeyWarnings", specKeyValidator.warnings()).build();
    }
}
