package vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule;

import java.util.List;
import java.util.Map;
import java.util.Set;

import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.BuildSnapshot;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.ProductCategory;

public interface CompatibilityRule {
    
    RuleTypeDescriptor descriptor();

    default String ruleCode() {
        return descriptor().ruleCode();
    }

    Set<String> usedSpecKeys();

    /** Trả về các khóa spec mà rule dùng theo đúng danh mục linh kiện. */
    default Map<ProductCategory, Set<String>> usedSpecKeysByCategory() {
        return Map.of();
    }

    List<RuleResult> evaluate(BuildSnapshot snapshot, RuleParameters parameters);
}
