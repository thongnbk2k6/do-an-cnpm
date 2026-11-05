package vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.out.cache;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.port.out.RuleConfigRepository;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.port.out.RuleSetCachePort;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.port.out.RuleSetLoadException;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.ActiveRule;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.CompatibilityRule;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.RuleCatalogConsistency;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.RuleConfig;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.RuleSet;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.RuleTypeRegistry;

/** Lưu snapshot rule bất biến trong bộ nhớ của tiến trình. */
public final class CachedRuleSetProvider implements RuleSetCachePort {

    private static final Logger log = LoggerFactory.getLogger(CachedRuleSetProvider.class);

    private final RuleConfigRepository repository;
    private final RuleTypeRegistry registry;

    private volatile RuleSet current;
    private volatile boolean ready;
    private long generation;

    public CachedRuleSetProvider(RuleConfigRepository repository, RuleTypeRegistry registry) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.registry = Objects.requireNonNull(registry, "registry");
    }

    @Override
    public RuleSet current() {
        RuleSet snapshot = current;
        if (snapshot == null) {
            throw new IllegalStateException("The compatibility rule set has not been loaded");
        }
        return snapshot;
    }

    @Override
    public synchronized void refresh() {
        try {
            List<RuleConfig> configs = repository.findAll();
            List<String> violations = RuleCatalogConsistency.violations(configs, registry);
            if (!violations.isEmpty()) {
                throw new RuleSetLoadException(
                        "Rule configuration is inconsistent: " + String.join("; ", violations));
            }

            List<ActiveRule> activeRules = new ArrayList<>();
            for (RuleConfig config : configs) {
                if (config.active()) {
                    CompatibilityRule rule = registry.find(config.ruleCode())
                            .orElseThrow(() -> new IllegalStateException(
                                    "No rule implementation is registered for " + config.ruleCode()));
                    activeRules.add(new ActiveRule(rule, config));
                }
            }

            long nextGeneration = generation + 1;
            RuleSet next = RuleSet.of(activeRules, nextGeneration);
            current = next;
            generation = nextGeneration;
            ready = true;
            log.info("Loaded {} active compatibility rules at generation {}", activeRules.size(), nextGeneration);
        } catch (RuleSetLoadException exception) {
            markRefreshFailed(exception);
            throw exception;
        } catch (RuntimeException exception) {
            RuleSetLoadException wrapped = new RuleSetLoadException(
                    "Failed to load compatibility rules", exception);
            markRefreshFailed(wrapped);
            throw wrapped;
        }
    }

    @Override
    public boolean ready() {
        return ready;
    }

    private void markRefreshFailed(RuleSetLoadException exception) {
        ready = false;
        log.error("Failed to refresh compatibility rules; retaining generation {}", generation, exception);
    }
}
