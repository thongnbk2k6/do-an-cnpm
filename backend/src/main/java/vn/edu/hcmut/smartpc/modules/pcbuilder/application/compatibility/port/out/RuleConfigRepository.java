package vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.port.out;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.RuleConfig;

public interface RuleConfigRepository {
    
    List<RuleConfig> findAll();

    Optional<RuleConfig> findById(UUID id);

    Optional<RuleConfig> findByRuleCode(String ruleCode);

    RuleConfig save(RuleConfig config);
}
