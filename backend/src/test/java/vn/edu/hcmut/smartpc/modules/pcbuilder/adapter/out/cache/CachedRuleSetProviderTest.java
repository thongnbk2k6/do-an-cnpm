package vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.out.cache;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.port.out.RuleConfigRepository;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.port.out.RuleSetLoadException;
import vn.edu.hcmut.smartpc.modules.pcbuilder.compatibility.support.CompatibilityFixtures;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.RuleConfig;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.RuleSet;

class CachedRuleSetProviderTest {

    @Test
    void publishesAnImmutableSnapshotAfterSuccessfulRefresh() {
        CachedRuleSetProvider provider = new CachedRuleSetProvider(
                new InMemoryRuleConfigRepository(CompatibilityFixtures.configs()),
                CompatibilityFixtures.registry());

        provider.refresh();

        assertThat(provider.ready()).isTrue();
        assertThat(provider.current().generation()).isEqualTo(1L);
        assertThat(provider.current().rules()).hasSize(CompatibilityFixtures.configs().size());
    }

    @Test
    void retainsThePreviousSnapshotButMarksCacheUnreadyWhenRefreshFails() {
        InMemoryRuleConfigRepository repository = new InMemoryRuleConfigRepository(CompatibilityFixtures.configs());
        CachedRuleSetProvider provider = new CachedRuleSetProvider(repository, CompatibilityFixtures.registry());
        provider.refresh();
        RuleSet previous = provider.current();
        repository.failReads = true;

        assertThatThrownBy(provider::refresh).isInstanceOf(RuleSetLoadException.class);

        assertThat(provider.current()).isSameAs(previous);
        assertThat(provider.ready()).isFalse();
    }

    @Test
    void currentFailsBeforeTheFirstSuccessfulLoad() {
        CachedRuleSetProvider provider = new CachedRuleSetProvider(
                new InMemoryRuleConfigRepository(CompatibilityFixtures.configs()),
                CompatibilityFixtures.registry());

        assertThatThrownBy(provider::current).isInstanceOf(IllegalStateException.class);
    }

    private static final class InMemoryRuleConfigRepository implements RuleConfigRepository {

        private final List<RuleConfig> configs;
        private boolean failReads;

        private InMemoryRuleConfigRepository(List<RuleConfig> configs) {
            this.configs = new ArrayList<>(configs);
        }

        @Override
        public List<RuleConfig> findAll() {
            if (failReads) {
                throw new IllegalStateException("Database is unavailable");
            }
            return List.copyOf(configs);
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
            throw new UnsupportedOperationException("Saving is not supported by this test repository");
        }
    }
}
