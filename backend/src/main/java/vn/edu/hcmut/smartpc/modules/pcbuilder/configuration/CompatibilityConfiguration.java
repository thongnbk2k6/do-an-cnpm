package vn.edu.hcmut.smartpc.modules.pcbuilder.configuration;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import java.time.Clock;
import java.util.Optional;
import java.util.UUID;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import vn.edu.hcmut.smartpc.modules.catalog.api.CatalogSpecApi;
import vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.out.cache.CachedRuleSetProvider;
import vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.out.health.CompatibilityHealthIndicator;
import vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.out.module.SpecCatalogModuleGateway;
import vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.out.persistence.RuleConfigJpaRepository;
import vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.out.persistence.RuleConfigRepositoryImpl;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.out.UnitOfWork;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.port.in.CheckCompatibilityUseCase;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.port.out.AuditPort;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.port.out.CandidateRuleEvaluatorPort;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.port.out.GoldenCaseSourcePort;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.port.out.RuleConfigRepository;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.port.out.RuleSetCachePort;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.port.out.RuleTestCaseRepository;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.port.out.SpecCatalogPort;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.service.CheckCompatibilityService;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.service.RuleAdminService;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.service.RuleTestSuite;
import vn.edu.hcmut.smartpc.modules.pcbuilder.configuration.startup.RuleRegistryValidator;
import vn.edu.hcmut.smartpc.modules.pcbuilder.configuration.startup.SpecKeyCatalogValidator;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.engine.CompatibilityEngine;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.FindingKind;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.RuleTypeRegistry;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.builtin.StandardRules;

/** Nơi ghép các thành phần của nghiệp vụ kiểm tra tương thích. */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(CompatibilityProperties.class)
public class CompatibilityConfiguration {

    @Bean
    public RuleTypeRegistry ruleTypeRegistry() {
        return new RuleTypeRegistry(StandardRules.all());
    }

    @Bean
    public CompatibilityEngine compatibilityEngine() {
        return new CompatibilityEngine();
    }

    @Bean
    public RuleConfigRepository ruleConfigRepository(RuleConfigJpaRepository jpa,
                                                     RuleTypeRegistry registry,
                                                     PlatformTransactionManager transactionManager) {
        return new RuleConfigRepositoryImpl(jpa, registry, new TransactionTemplate(transactionManager));
    }

    @Bean
    public RuleSetCachePort ruleSetCachePort(RuleConfigRepository repository, RuleTypeRegistry registry) {
        return new CachedRuleSetProvider(repository, registry);
    }

    @Bean
    public CheckCompatibilityUseCase checkCompatibilityUseCase(RuleSetCachePort ruleSetCache,
                                                               CompatibilityEngine engine,
                                                               MeterRegistry registry) {
        var checks = new CheckCompatibilityService(ruleSetCache, engine);
        Counter failures = Counter.builder("pcbuilder.compatibility.rule.failures")
                .description("Failed compatibility rule executions during runtime checks")
                .register(registry);
        return snapshot -> {
            var report = checks.check(snapshot);
            report.findings().stream().filter(finding -> finding.kind() == FindingKind.RULE_FAILURE)
                    .forEach(finding -> failures.increment());
            return report;
        };
    }

    @Bean
    @ConditionalOnBean(CatalogSpecApi.class)
    public SpecCatalogPort specCatalogPort(CatalogSpecApi catalogSpecApi) {
        return new SpecCatalogModuleGateway(catalogSpecApi);
    }

    @Bean
    public RuleRegistryValidator ruleRegistryValidator(RuleConfigRepository repository,
                                                      RuleTypeRegistry registry) {
        return new RuleRegistryValidator(repository, registry);
    }

    @Bean
    public SpecKeyCatalogValidator specKeyCatalogValidator(
            RuleTypeRegistry registry,
            ObjectProvider<SpecCatalogPort> specCatalogProvider,
            CompatibilityProperties properties) {
        return new SpecKeyCatalogValidator(registry,
                Optional.ofNullable(specCatalogProvider.getIfAvailable()),
                properties.specKeyCheckStrict());
    }

    @Bean
    public SmartInitializingSingleton compatibilityStartup(
            RuleRegistryValidator ruleRegistryValidator,
            SpecKeyCatalogValidator specKeyCatalogValidator,
            RuleSetCachePort ruleSetCache) {
        return () -> {
            specKeyCatalogValidator.validate(ruleRegistryValidator.validate());
            ruleSetCache.refresh();
        };
    }

    @Bean
    public HealthIndicator compatibilityHealthIndicator(RuleSetCachePort ruleSetCache,
                                                        SpecKeyCatalogValidator specKeyCatalogValidator) {
        return new CompatibilityHealthIndicator(ruleSetCache, specKeyCatalogValidator);
    }

    @Bean
    public RuleTestSuite ruleTestSuite(RuleTestCaseRepository testCases,
                                       GoldenCaseSourcePort golden,
                                       CandidateRuleEvaluatorPort evaluator) {
        return new RuleTestSuite(testCases, golden, evaluator);
    }

    @Bean
    public RuleAdminService ruleAdminService(RuleConfigRepository rules,
                                             RuleTestCaseRepository testCases,
                                             RuleTestSuite suite,
                                             RuleSetCachePort cache,
                                             AuditPort audit,
                                             UnitOfWork unitOfWork) {
        return new RuleAdminService(rules, testCases, suite, cache, audit, unitOfWork,
                Clock.systemUTC(), UUID::randomUUID);
    }
}
