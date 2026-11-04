package vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.builtin;

import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;

class StandardRulesTest {

    @Test
    void registersAllTwelveBuiltInRulesExactlyOnce() {
        var rules = StandardRules.all();
        var codes = rules.stream().map(rule -> rule.ruleCode()).collect(Collectors.toSet());

        assertEquals(12, rules.size());
        assertEquals(Set.of(
                RuleCodes.CPU_MOTHERBOARD_SOCKET,
                RuleCodes.MEMORY_TYPE,
                RuleCodes.MEMORY_CAPACITY,
                RuleCodes.CASE_FORM_FACTOR,
                RuleCodes.PSU_WATTAGE,
                RuleCodes.GPU_LENGTH,
                RuleCodes.COOLER_SOCKET,
                RuleCodes.COOLER_HEIGHT,
                RuleCodes.COOLER_TDP,
                RuleCodes.STORAGE_INTERFACE,
                RuleCodes.PSU_CASE_FIT,
                RuleCodes.GPU_PRESENCE), codes);
    }
}
