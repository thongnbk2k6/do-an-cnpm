package vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.out.persistence;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Repository Spring Data JPA cho entity cấu hình rule. */
public interface RuleConfigJpaRepository extends JpaRepository<RuleConfigJpaEntity, UUID> {

    Optional<RuleConfigJpaEntity> findByRuleCode(String ruleCode);

    List<RuleConfigJpaEntity> findAllByOrderByRuleCodeAsc();
}
