package vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.builtin;

import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.BuildSnapshot;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.ComponentView;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.ProductCategory;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.Severity;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.CompatibilityRule;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.RuleParameters;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.RuleResult;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.RuleTypeDescriptor;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.support.SpecKeys.INTEGRATED_GPU;

public final class GpuPresenceRule implements CompatibilityRule {

    private static final RuleTypeDescriptor DESCRIPTOR = new RuleTypeDescriptor(
            RuleCodes.GPU_PRESENCE,
            "Display output without a dedicated GPU",
            "A build without a dedicated graphics card needs a CPU with integrated graphics to provide display output.",
            Severity.SUGGESTION,
            false,
            Set.of("cpuName"),
            List.of(),
            "The build has no dedicated graphics card and {cpuName} has no integrated graphics; a GPU is needed for display output.",
            "Add a graphics card or choose a CPU with integrated graphics if gaming performance is not required.");

    @Override
    public RuleTypeDescriptor descriptor() {
        return DESCRIPTOR;
    }

    @Override
    public Set<String> usedSpecKeys() {
        return Set.of(INTEGRATED_GPU);
    }

    @Override
    public Map<ProductCategory, Set<String>> usedSpecKeysByCategory() {
        return Map.of(ProductCategory.CPU, Set.of(INTEGRATED_GPU));
    }

    @Override
    public List<RuleResult> evaluate(BuildSnapshot snapshot, RuleParameters parameters) {
        if (snapshot.one(ProductCategory.GPU).isPresent()) {
            return List.of();
        }
        Optional<ComponentView> cpu = snapshot.one(ProductCategory.CPU);
        if (cpu.isEmpty()) {
            return List.of();
        }

        ComponentView processor = cpu.get();
        Optional<Boolean> hasIntegratedGraphics = processor.specs().bool(INTEGRATED_GPU);
        if (hasIntegratedGraphics.isEmpty()) {
            return List.of(RuleResult.missingData(processor.productId(), processor.name(), INTEGRATED_GPU));
        }
        if (hasIntegratedGraphics.get()) {
            return List.of();
        }
        return List.of(RuleResult.violation(List.of(processor.productId()), Map.of("cpuName", processor.name())));
    }
}
