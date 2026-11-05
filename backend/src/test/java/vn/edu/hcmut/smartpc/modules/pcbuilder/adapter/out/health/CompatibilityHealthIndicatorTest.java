package vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.out.health;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.boot.actuate.health.Status;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.port.out.RuleSetCachePort;
import vn.edu.hcmut.smartpc.modules.pcbuilder.compatibility.support.CompatibilityFixtures;
import vn.edu.hcmut.smartpc.modules.pcbuilder.configuration.startup.SpecKeyCatalogValidator;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.RuleSet;

class CompatibilityHealthIndicatorTest {

    @Test
    void reportsDownUntilTheRuleCacheIsReadyAndIncludesCatalogWarnings() {
        SpecKeyCatalogValidator validator = new SpecKeyCatalogValidator(
                CompatibilityFixtures.registry(), Optional.empty(), false);
        validator.validate(CompatibilityFixtures.configs());
        RuleSetCachePort cache = new RuleSetCachePort() {
            @Override
            public RuleSet current() {
                throw new UnsupportedOperationException();
            }

            @Override
            public void refresh() {
                throw new UnsupportedOperationException();
            }

            @Override
            public boolean ready() {
                return false;
            }
        };
        CompatibilityHealthIndicator indicator = new CompatibilityHealthIndicator(cache, validator);

        var health = indicator.health();

        assertThat(health.getStatus()).isEqualTo(Status.DOWN);
        assertThat(health.getDetails()).containsKey("specKeyWarnings");
    }
}
