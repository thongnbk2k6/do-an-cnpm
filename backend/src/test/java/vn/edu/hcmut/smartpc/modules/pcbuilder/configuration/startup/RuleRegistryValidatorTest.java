package vn.edu.hcmut.smartpc.modules.pcbuilder.configuration.startup;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.port.out.RuleConfigRepository;
import vn.edu.hcmut.smartpc.modules.pcbuilder.compatibility.support.CompatibilityFixtures;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.RuleConfig;

class RuleRegistryValidatorTest {

    @Test
    void returnsTheValidatedConfigurationSnapshot() {
        List<RuleConfig> configs = CompatibilityFixtures.configs();
        RuleRegistryValidator validator = new RuleRegistryValidator(
                new StubRepository(configs), CompatibilityFixtures.registry());

        assertThat(validator.validate()).containsExactlyElementsOf(configs);
    }

    @Test
    void stopsStartupWhenAConfigurationIsMissing() {
        List<RuleConfig> configs = CompatibilityFixtures.configs();
        RuleRegistryValidator validator = new RuleRegistryValidator(
                new StubRepository(configs.subList(1, configs.size())), CompatibilityFixtures.registry());

        assertThatThrownBy(validator::validate)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Missing configuration");
    }

    private record StubRepository(List<RuleConfig> configs) implements RuleConfigRepository {
        @Override
        public List<RuleConfig> findAll() {
            return configs;
        }

        @Override
        public Optional<RuleConfig> findById(UUID id) {
            return configs.stream().filter(config -> config.id().equals(id)).findFirst();
        }

        @Override
        public Optional<RuleConfig> findByRuleCode(String ruleCode) {
            return configs.stream().filter(config -> config.ruleCode().equals(ruleCode)).findFirst();
        }

        @Override
        public RuleConfig save(RuleConfig config) {
            throw new UnsupportedOperationException();
        }
    }
}
