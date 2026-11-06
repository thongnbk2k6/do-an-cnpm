package vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.out.persistence.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.out.persistence.entity.RuleTestCaseJpaEntity;

public interface RuleTestCaseJpaRepository extends JpaRepository<RuleTestCaseJpaEntity, UUID> {

    List<RuleTestCaseJpaEntity> findByRuleIdOrderByCreatedAtAsc(UUID ruleId);

    Optional<RuleTestCaseJpaEntity> findByIdAndRuleId(UUID id, UUID ruleId);
}
