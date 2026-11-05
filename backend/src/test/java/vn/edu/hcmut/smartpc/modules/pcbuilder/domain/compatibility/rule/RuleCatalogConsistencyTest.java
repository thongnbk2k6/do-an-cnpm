package vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import vn.edu.hcmut.smartpc.modules.pcbuilder.compatibility.support.CompatibilityFixtures;

class RuleCatalogConsistencyTest {

    @Test
    void acceptsCompleteConfigurationsForRegisteredRules() {
        assertThat(RuleCatalogConsistency.violations(
                CompatibilityFixtures.configs(), CompatibilityFixtures.registry())).isEmpty();
    }

    @Test
    void reportsConfigurationsMissingFromTheDatabaseSnapshot() {
        List<RuleConfig> configs = CompatibilityFixtures.configs();
        List<String> violations = RuleCatalogConsistency.violations(
                configs.subList(1, configs.size()), CompatibilityFixtures.registry());

        assertThat(violations).contains("Missing configuration for rule CPU_MOTHERBOARD_SOCKET");
    }

    @Test
    void reportsDuplicateConfigurations() {
        List<RuleConfig> configs = new ArrayList<>(CompatibilityFixtures.configs());
        configs.add(configs.get(0));

        assertThat(RuleCatalogConsistency.violations(
                configs, CompatibilityFixtures.registry()))
                .contains("Duplicate configuration for rule CPU_MOTHERBOARD_SOCKET");
    }
}
