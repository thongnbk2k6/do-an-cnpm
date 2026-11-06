package vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.Severity;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.builtin.CpuMotherboardSocketRule;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.builtin.MemoryCapacityRule;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.builtin.PsuWattageRule;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.error.DomainException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RuleConfigTest {

    private static final Instant NOW = Instant.parse("2026-10-31T00:00:00Z");
    private static final RuleTypeDescriptor SOCKET = new CpuMotherboardSocketRule().descriptor();
    private static final RuleTypeDescriptor PSU = new PsuWattageRule().descriptor();
    private static final RuleTypeDescriptor MEM = new MemoryCapacityRule().descriptor();

    private static RuleConfig config(RuleTypeDescriptor type, boolean active,
            Map<String, Object> parameters, String template) {
        return RuleConfig.create(UUID.randomUUID(), type, type.defaultSeverity(), active, parameters,
                template, type.defaultSuggestedAction(), NOW);
    }

    @Test
    void mandatoryRuleCannotBeDisabled() {
        DomainException ex = assertThrows(DomainException.class,
                () -> config(SOCKET, false, Map.of(), SOCKET.defaultMessageTemplate()));

        assertEquals(RuleErrorCode.RULE_MANDATORY_CANNOT_DISABLE, ex.code());
    }

    @Test
    void optionalRuleCanBeDisabled() {
        RuleConfig config = config(MEM, false, Map.of(), MEM.defaultMessageTemplate());

        assertFalse(config.active());
    }

    @Test
    void omittedParametersTakeDefaults() {
        RuleConfig config = config(PSU, true, Map.of(), PSU.defaultMessageTemplate());

        assertEquals(50L, config.parameters().get("baseLoadW"));
        assertEquals(15L, config.parameters().get("safetyMarginPercent"));
    }

    @Test
    void unknownPlaceholderIsRejected() {
        DomainException ex = assertThrows(DomainException.class,
                () -> config(SOCKET, true, Map.of(), "Socket {cpuSocket} và {khongCoTrong}"));

        assertEquals(RuleErrorCode.RULE_TEMPLATE_INVALID, ex.code());
    }

    @Test
    void blankTemplateIsRejected() {
        DomainException ex = assertThrows(DomainException.class,
                () -> config(SOCKET, true, Map.of(), "   "));

        assertEquals(RuleErrorCode.RULE_TEMPLATE_INVALID, ex.code());
    }

    @Test
    void templateLongerThanLimitIsRejected() {
        DomainException ex = assertThrows(DomainException.class,
                () -> config(SOCKET, true, Map.of(), "x".repeat(RuleConfig.MAX_TEXT_LENGTH + 1)));

        assertEquals(RuleErrorCode.RULE_TEMPLATE_INVALID, ex.code());
    }

    @Test
    void parameterOutOfRangeIsRejected() {
        DomainException ex = assertThrows(DomainException.class,
                () -> config(PSU, true, Map.of("safetyMarginPercent", 101), PSU.defaultMessageTemplate()));

        assertEquals(RuleErrorCode.RULE_PARAMETERS_INVALID, ex.code());
    }

    @Test
    void unknownParameterIsRejected() {
        DomainException ex = assertThrows(DomainException.class,
                () -> config(PSU, true, Map.of("khongCoTrong", 1), PSU.defaultMessageTemplate()));

        assertEquals(RuleErrorCode.RULE_PARAMETERS_INVALID, ex.code());
    }

    @Test
    void numericStringParameterIsRejected() {
        DomainException ex = assertThrows(DomainException.class,
                () -> config(PSU, true, Map.of("baseLoadW", "50"), PSU.defaultMessageTemplate()));

        assertEquals(RuleErrorCode.RULE_PARAMETERS_INVALID, ex.code());
    }

    @Test
    void restoreAlsoEnforcesMandatoryRule() {
        DomainException ex = assertThrows(DomainException.class,
                () -> RuleConfig.restore(UUID.randomUUID(), SOCKET, Severity.BLOCKING, false,
                        Map.of(), SOCKET.defaultMessageTemplate(), SOCKET.defaultSuggestedAction(), 3L, NOW));

        assertEquals(RuleErrorCode.RULE_MANDATORY_CANNOT_DISABLE, ex.code());
    }

    @Test
    void validParametersAreAcceptedAndStored() {
        RuleConfig psu = RuleConfig.create(UUID.randomUUID(), PSU, PSU.defaultSeverity(), true,
                Map.of("baseLoadW", 60L, "safetyMarginPercent", 15L), PSU.defaultMessageTemplate(),
                PSU.defaultSuggestedAction(), NOW);

        RuleConfig changed = psu.withParameters(Map.of("base_load_w", 60L, "safety_margin_percent", 15L), NOW);

        assertEquals(60L, changed.parameters().get("base_load_w"));
        assertEquals(15L, changed.parameters().get("safety_margin_percent"));
    }

    @Test
    void negativeParameterValueIsRejectedWithFieldIssue() {
        RuleConfig psu = RuleConfig.create(UUID.randomUUID(), PSU, PSU.defaultSeverity(), true,
                Map.of(), PSU.defaultMessageTemplate(), PSU.defaultSuggestedAction(), NOW);

        DomainException ex = assertThrows(DomainException.class,
                () -> psu.withParameters(Map.of("base_load_w", -1L), NOW));

        assertEquals(RuleErrorCode.RULE_PARAMETERS_INVALID, ex.code());
        assertEquals(1, ex.fieldIssues().size());
    }

    @Test
    void malformedParameterKeyIsRejected() {
        RuleConfig psu = RuleConfig.create(UUID.randomUUID(), PSU, PSU.defaultSeverity(), true,
                Map.of(), PSU.defaultMessageTemplate(), PSU.defaultSuggestedAction(), NOW);

        DomainException ex = assertThrows(DomainException.class,
                () -> psu.withParameters(Map.of("BaseLoad", 50L), NOW));

        assertEquals(RuleErrorCode.RULE_PARAMETERS_INVALID, ex.code());
    }

    @Test
    void asActiveForTestEnablesRuleAndKeepsOtherFields() {
        RuleConfig cooler = RuleConfig.create(UUID.randomUUID(), MEM, MEM.defaultSeverity(), false,
                Map.of(), MEM.defaultMessageTemplate(), MEM.defaultSuggestedAction(), NOW);

        RuleConfig forTest = cooler.asActiveForTest();

        assertTrue(forTest.active());
        assertEquals(cooler.parameters(), forTest.parameters());
        assertEquals(cooler.ruleCode(), forTest.ruleCode());
        assertFalse(cooler.active());
    }
}
