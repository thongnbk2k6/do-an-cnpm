package vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.out.persistence.adapter;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.out.persistence.codec.RuleJsonCodec;
import vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.out.persistence.entity.RuleTestCaseJpaEntity;
import vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.out.persistence.repository.RuleTestCaseJpaRepository;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.port.out.RuleTestCaseRepository;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.RuleTestCase;

/** Triển khai RuleTestCaseRepository bằng Spring Data JPA (R4). */
@Component
public class RuleTestCaseRepositoryImpl implements RuleTestCaseRepository {

    private final RuleTestCaseJpaRepository jpa;
    private final RuleJsonCodec codec;

    public RuleTestCaseRepositoryImpl(RuleTestCaseJpaRepository jpa, RuleJsonCodec codec) {
        this.jpa = Objects.requireNonNull(jpa, "jpa");
        this.codec = Objects.requireNonNull(codec, "codec");
    }

    @Override
    @Transactional(readOnly = true)
    public List<RuleTestCase> findByRuleId(UUID ruleId) {
        Objects.requireNonNull(ruleId, "ruleId");
        return jpa.findByRuleIdOrderByCreatedAtAsc(ruleId).stream()
                .map(this::toDomain)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<RuleTestCase> findByIdAndRuleId(UUID testCaseId, UUID ruleId) {
        Objects.requireNonNull(testCaseId, "testCaseId");
        Objects.requireNonNull(ruleId, "ruleId");
        return jpa.findByIdAndRuleId(testCaseId, ruleId).map(this::toDomain);
    }

    @Override
    @Transactional
    public RuleTestCase save(RuleTestCase testCase) {
        Objects.requireNonNull(testCase, "testCase");
        String payloadJson = codec.writeSnapshot(testCase.payload());
        String expectedJson = codec.writeExpected(testCase.expectedFindings());
        RuleTestCaseJpaEntity entity = new RuleTestCaseJpaEntity(
                testCase.id(),
                testCase.ruleId(),
                testCase.name(),
                testCase.description(),
                payloadJson,
                expectedJson,
                testCase.createdAt());
        RuleTestCaseJpaEntity saved = jpa.save(entity);
        return toDomain(saved);
    }

    @Override
    @Transactional
    public void delete(UUID testCaseId) {
        Objects.requireNonNull(testCaseId, "testCaseId");
        jpa.deleteById(testCaseId);
    }

    private RuleTestCase toDomain(RuleTestCaseJpaEntity entity) {
        return new RuleTestCase(
                entity.getId(),
                entity.getRuleId(),
                entity.getName(),
                entity.getDescription(),
                codec.readSnapshot(entity.getPayload()),
                codec.readExpected(entity.getExpectedFindings()),
                entity.getCreatedAt());
    }
}
