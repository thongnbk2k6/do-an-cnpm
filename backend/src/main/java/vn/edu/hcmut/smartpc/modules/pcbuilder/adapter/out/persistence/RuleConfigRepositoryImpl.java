package vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.out.persistence;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.transaction.support.TransactionOperations;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.port.out.RuleConfigRepository;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.Severity;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.CompatibilityRule;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.ParameterSpec;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.RuleConfig;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.RuleErrorCode;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.RuleParameters;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.RuleTypeRegistry;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.error.DomainException;

/**
 * Triển khai {@link RuleConfigRepository} bằng Spring Data JPA.
 */
public final class RuleConfigRepositoryImpl implements RuleConfigRepository {

    private final RuleConfigJpaRepository jpa;
    private final RuleTypeRegistry registry;
    private final TransactionOperations transactions;

    public RuleConfigRepositoryImpl(RuleConfigJpaRepository jpa,
                                    RuleTypeRegistry registry,
                                    TransactionOperations transactions) {
        this.jpa = Objects.requireNonNull(jpa, "jpa");
        this.registry = Objects.requireNonNull(registry, "registry");
        this.transactions = Objects.requireNonNull(transactions, "transactions");
    }

    @Override
    public List<RuleConfig> findAll() {
        return jpa.findAllByOrderByRuleCodeAsc().stream()
                .map(this::toDomain)
                .toList();
    }

    @Override
    public Optional<RuleConfig> findById(UUID id) {
        Objects.requireNonNull(id, "id");
        return jpa.findById(id).map(this::toDomain);
    }

    @Override
    public Optional<RuleConfig> findByRuleCode(String ruleCode) {
        Objects.requireNonNull(ruleCode, "ruleCode");
        return jpa.findByRuleCode(ruleCode).map(this::toDomain);
    }

    @Override
    public RuleConfig save(RuleConfig config) {
        Objects.requireNonNull(config, "config");
        return transactions.execute(status -> saveInTransaction(config));
    }

    private RuleConfig saveInTransaction(RuleConfig config) {
        RuleConfigJpaEntity entity = jpa.findById(config.id())
                .orElseThrow(() -> new DomainException(
                        RuleErrorCode.RULE_NOT_FOUND,
                        "Không tìm thấy cấu hình quy tắc.",
                        Map.of("ruleId", config.id())));

        Long storedVersion = entity.getVersion();
        if (storedVersion == null || storedVersion.longValue() != config.version()) {
            throw conflict(config.id(), config.version());
        }

        entity.applyChanges(
                config.severity().name(),
                config.active(),
                toPersistenceParameters(config.type().parameterSpecs(), config.parameters()),
                config.messageTemplate(),
                config.suggestedAction(),
                config.updatedAt());

        try {
            return toDomain(jpa.saveAndFlush(entity));
        } catch (OptimisticLockingFailureException exception) {
            throw conflict(config.id(), config.version());
        }
    }

    private static DomainException conflict(UUID ruleId, long expectedVersion) {
        return new DomainException(
                RuleErrorCode.RULE_CONCURRENT_UPDATE,
                "Cấu hình quy tắc đã thay đổi. Vui lòng tải lại và thử lại.",
                Map.of("ruleId", ruleId, "expectedVersion", expectedVersion));
    }

    private RuleConfig toDomain(RuleConfigJpaEntity entity) {
        String ruleCode = entity.getRuleCode();
        if (ruleCode == null) {
            throw new IllegalStateException("Rule configuration is missing its rule code");
        }

        CompatibilityRule rule = registry.find(ruleCode)
                .orElseThrow(() -> new IllegalStateException(
                        "No rule implementation is registered for configuration " + ruleCode));

        return RuleConfig.restore(
                entity.getId(),
                rule.descriptor(),
                Severity.valueOf(entity.getSeverity()),
                entity.isActive(),
                toDomainParameters(entity.getParameters()),
                entity.getMessageTemplate(),
                entity.getSuggestedAction(),
                entity.getVersion(),
                entity.getUpdatedAt());
    }

    private static Map<String, Long> toPersistenceParameters(
            List<ParameterSpec> parameterSpecs, RuleParameters parameters) {
        Map<String, Long> values = new LinkedHashMap<>();
        for (ParameterSpec spec : parameterSpecs) {
            values.put(spec.key(), parameters.get(spec.key()));
        }
        return Map.copyOf(values);
    }

    private static Map<String, Object> toDomainParameters(Map<String, Long> parameters) {
        Map<String, Object> values = new LinkedHashMap<>();
        parameters.forEach(values::put);
        return values;
    }
}
