package vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.builtin;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.OptionalLong;
import java.util.Set;

import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.BuildSnapshot;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.ComponentView;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.Severity;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.CompatibilityRule;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.ParameterSpec;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.RuleParameters;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.RuleResult;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.RuleTypeDescriptor;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.support.PowerEstimator;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.ProductCategory;

import static vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.support.SpecKeys.CPU_MAX_SUSTAINED_POWER_W;
import static vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.support.SpecKeys.GPU_BOARD_POWER_W;
import static vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.support.SpecKeys.WATTAGE_W;

public final class PsuWattageRule implements CompatibilityRule {
    
    public static final String PARAM_BASE_LOAD_W = "baseLoadW";
    public static final String PARAM_SAFETY_MARGIN_PERCENT = "safetyMarginPercent";

    private static final RuleTypeDescriptor DESCRIPTOR = new RuleTypeDescriptor(
            RuleCodes.PSU_WATTAGE,
            "Công suất bộ nguồn",
            "Bộ nguồn phải đáp ứng công suất tải liên tục ước tính. Kết quả này không bảo đảm khả năng đáp ứng các đợt tăng công suất đột ngột.",
            Severity.BLOCKING,
            true,
            Set.of("wattageW", "requiredPsuW"),
            List.of(
                    new ParameterSpec(PARAM_BASE_LOAD_W, 0, 300, PowerEstimator.DEFAULT_BASE_LOAD_W, "Công suất tải cơ bản (W)"),
                    new ParameterSpec(PARAM_SAFETY_MARGIN_PERCENT, 0, 100,
                            PowerEstimator.DEFAULT_SAFETY_MARGIN_PERCENT, "Biên dự phòng (%)")),
            "Bộ nguồn {wattageW} W thấp hơn mức tối thiểu ước tính {requiredPsuW} W cho tải liên tục.",
            "Chọn bộ nguồn có công suất ít nhất bằng mức ước tính.");

    @Override 
    public RuleTypeDescriptor descriptor() {
        return DESCRIPTOR;
    }

    @Override 
    public Set<String> usedSpecKeys() {
        return Set.of(CPU_MAX_SUSTAINED_POWER_W, GPU_BOARD_POWER_W, WATTAGE_W);
    }

    @Override
    public Map<ProductCategory, Set<String>> usedSpecKeysByCategory() {
        return Map.of(ProductCategory.CPU, Set.of(CPU_MAX_SUSTAINED_POWER_W),
                ProductCategory.GPU, Set.of(GPU_BOARD_POWER_W), ProductCategory.PSU, Set.of(WATTAGE_W));
    }

    @Override 
    public List<RuleResult> evaluate(BuildSnapshot snapshot, RuleParameters parameters) {
        Objects.requireNonNull(snapshot, "snapshot");
        Objects.requireNonNull(parameters, "parameters");

        ComponentView psu = snapshot.one(ProductCategory.PSU).orElse(null);
        ComponentView cpu = snapshot.one(ProductCategory.CPU).orElse(null);
        if (psu == null || cpu == null) return List.of();

        List<RuleResult> results = new ArrayList<>();
        OptionalLong cpuMax = cpu.specs().number(CPU_MAX_SUSTAINED_POWER_W);
        if (cpuMax.isEmpty()) {
            results.add(RuleResult.missingData(cpu.productId(), cpu.name(), CPU_MAX_SUSTAINED_POWER_W));
        }

        long gpuPower = 0L;
        ComponentView gpu = snapshot.one(ProductCategory.GPU).orElse(null);
        if (gpu != null) {
            OptionalLong gpuW = gpu.specs().number(GPU_BOARD_POWER_W);
            if (gpuW.isEmpty()) {
                results.add(RuleResult.missingData(gpu.productId(), gpu.name(), GPU_BOARD_POWER_W));
            } else {
                gpuPower = gpuW.getAsLong();
            }
        }


        OptionalLong wattage = psu.specs().number(WATTAGE_W);
        if (wattage.isEmpty()) {
            results.add(RuleResult.missingData(psu.productId(), psu.name(), WATTAGE_W));
        }

        if (!results.isEmpty()) return results;

        PowerEstimator.Estimate estimate = PowerEstimator.estimate(
                parameters.get(PARAM_BASE_LOAD_W), 
                cpuMax.getAsLong(), 
                gpuPower, 
                (int) parameters.get(PARAM_SAFETY_MARGIN_PERCENT));

        if (wattage.getAsLong() < estimate.requiredPsuW()) {
            results.add(RuleResult.violation(List.of(psu.productId()), 
                    Map.of("wattageW", wattage.getAsLong(), "requiredPsuW", estimate.requiredPsuW())));
        }
        
        return results;
    }
}
