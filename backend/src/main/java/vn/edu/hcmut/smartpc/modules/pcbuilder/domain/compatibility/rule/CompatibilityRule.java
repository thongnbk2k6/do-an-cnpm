package vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule;

import java.util.List;
import java.util.Set;

import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.BuildSnapshot;

public interface CompatibilityRule {
    
    RuleTypeDescriptor descriptor();

    default String ruleCode() {
        return descriptor().ruleCode();
    }

    Set<String> usedSpecKeys();

    List<RuleResult> evaluate(BuildSnapshot snapshot, RuleParameters parameters);
}
