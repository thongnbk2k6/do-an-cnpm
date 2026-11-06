package vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.engine;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;

import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.BuildSnapshot;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.CompatibilityReport;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.ComponentView;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.Finding;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.FindingKind;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.PowerSummary;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.Severity;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.ActiveRule;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.RuleParameters;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.RuleResult;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.RuleSet;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.builtin.PsuWattageRule;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.builtin.RuleCodes;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.support.MessageCatalog;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.support.MessageRenderer;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.support.PowerEstimator;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.support.SpecKeys;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.ProductCategory;

public final class CompatibilityEngine {
    
    private static final Logger LOG = Logger.getLogger(CompatibilityEngine.class.getName());

    private static final Comparator<Finding> DISPLAY_ORDER = Comparator
            .comparing((Finding f) -> f.severity().order())
            .thenComparing(f -> f.ruleCode())
            .thenComparing(f -> f.productIds().toString());

    public CompatibilityReport evaluate(BuildSnapshot snapshot, RuleSet ruleSet) {
        Objects.requireNonNull(snapshot, "snapshot");
        Objects.requireNonNull(ruleSet, "ruleSet");

        List<Finding> findings = new ArrayList<>();
        List<UUID> componentIds = snapshot.components().stream()
                .map(c -> c.productId())
                .distinct()
                .toList();

        for (ActiveRule active : ruleSet.rules()) {
            List<RuleResult> results;
            try {
                results = active.rule().evaluate(snapshot, active.config().parameters());
            } catch (RuntimeException ex) {
                String code = active.rule().ruleCode();
                LOG.log(Level.SEVERE, "Compatibility rule " + code + " failed", ex);
                findings.add(new Finding(FindingKind.RULE_FAILURE, Severity.BLOCKING, code, componentIds,
                        MessageCatalog.ruleFailureMessage(code), MessageCatalog.ruleFailureAction()));
                continue;
            }
            for (RuleResult result : results) {
                findings.add(toFinding(active, result));
            }
        }
        
        findings.sort(DISPLAY_ORDER);
        return new CompatibilityReport(findings, powerSummary(snapshot, ruleSet));
    }

    private static Finding toFinding(ActiveRule active, RuleResult result) {
        String code = active.rule().ruleCode();
        if (result instanceof RuleResult.Violation violation) {
            return new Finding(FindingKind.RULE_VIOLATION, active.config().severity(), code, violation.productIds(),
                    MessageRenderer.render(active.config().messageTemplate(), violation.params()),
                    active.config().suggestedAction());
        }
        RuleResult.MissingData missing = (RuleResult.MissingData) result;
        if (active.rule().descriptor().mandatory()) {
            return new Finding(FindingKind.MISSING_CRITICAL_DATA, Severity.BLOCKING, code, missing.productIds(),
                    MessageCatalog.missingDataMessage(missing.productName(), missing.specKey()),
                    MessageCatalog.missingDataAction(missing.specKey()));
        }
        return new Finding(FindingKind.MISSING_DATA, Severity.WARNING, code, missing.productIds(),
                MessageCatalog.missingDataMessage(missing.productName(), missing.specKey()),
                MessageCatalog.missingDataAction(missing.specKey()));
    }

    private static PowerSummary powerSummary(BuildSnapshot snapshot, RuleSet ruleSet) {
        RuleParameters params = ruleSet.find(RuleCodes.PSU_WATTAGE)
                .map(active -> active.config().parameters())
                .orElseGet(() -> RuleParameters.defaults(new PsuWattageRule().descriptor()));

        Long psuW = snapshot.one(ProductCategory.PSU)
                .map(c -> numberOf(c, SpecKeys.WATTAGE_W))
                .orElse(null);

        Optional<ComponentView> cpu = snapshot.one(ProductCategory.CPU);
        if (cpu.isEmpty()) {
            return new PowerSummary(null, null, psuW);
        }
        Long cpuMax = numberOf(cpu.get(), SpecKeys.CPU_MAX_SUSTAINED_POWER_W);

        Optional<ComponentView> gpu = snapshot.one(ProductCategory.GPU);
        Long gpuPower = gpu.isPresent() ? numberOf(gpu.get(), SpecKeys.GPU_BOARD_POWER_W) : Long.valueOf(0L);

        try {
            PowerEstimator.Estimate estimate = PowerEstimator.estimate(params.get(PsuWattageRule.PARAM_BASE_LOAD_W), 
                    cpuMax, gpuPower, (int) params.get(PsuWattageRule.PARAM_SAFETY_MARGIN_PERCENT));
            return new PowerSummary(estimate.sustainedLoadW(), estimate.requiredPsuW(), psuW);
        } catch (RuntimeException ex) {
            LOG.log(Level.WARNING, "Power estimate could not be computed", ex);
            return new PowerSummary(null, null, psuW);
        }
    }

    private static Long numberOf(ComponentView component, String key) {
        OptionalLong value = component.specs().number(key);
        return value.isPresent() ? value.getAsLong() : null;
    }
}
