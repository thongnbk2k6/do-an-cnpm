package vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule;

import java.util.Set;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.builtin.RuleCodes;

/**
 * Danh sách 4 rule tương thích cốt lõi bắt buộc, tuyệt đối không được tắt (plan §4.4, API-62).
 */
public final class MandatoryRules {

    private static final Set<String> MANDATORY_CODES = Set.of(
            RuleCodes.CPU_MOTHERBOARD_SOCKET,
            RuleCodes.MEMORY_TYPE,
            RuleCodes.CASE_FORM_FACTOR,
            RuleCodes.PSU_WATTAGE
    );

    private MandatoryRules() {
    }

    public static boolean isMandatory(String ruleCode) {
        return ruleCode != null && MANDATORY_CODES.contains(ruleCode);
    }

    public static Set<String> codes() {
        return MANDATORY_CODES;
    }
}
