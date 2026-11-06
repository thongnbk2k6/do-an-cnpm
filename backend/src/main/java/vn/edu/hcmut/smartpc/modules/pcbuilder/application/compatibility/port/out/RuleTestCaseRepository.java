package vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.port.out;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.RuleTestCase;

/** Port lưu trữ test case của rule (plan §3, §4.5). */
public interface RuleTestCaseRepository {

    List<RuleTestCase> findByRuleId(UUID ruleId);

    Optional<RuleTestCase> findByIdAndRuleId(UUID testCaseId, UUID ruleId);

    RuleTestCase save(RuleTestCase testCase);

    void delete(UUID testCaseId);
}
