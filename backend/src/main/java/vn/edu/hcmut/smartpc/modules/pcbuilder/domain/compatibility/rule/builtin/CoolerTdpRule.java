package vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.builtin;

import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.BuildSnapshot;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.ComponentView;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.ProductCategory;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.Severity;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.CompatibilityRule;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.RuleParameters;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.RuleResult;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.RuleTypeDescriptor;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.Set;

import static vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.support.SpecKeys.MAX_TDP_W;
import static vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.support.SpecKeys.TDP_W;

public final class CoolerTdpRule implements CompatibilityRule {

    private static final RuleTypeDescriptor DESCRIPTOR = new RuleTypeDescriptor(
            RuleCodes.COOLER_TDP,
            "TDP của CPU và khả năng tản nhiệt",
            "TDP của CPU không nên vượt quá mức TDP tối đa của tản nhiệt. Giá trị TDP do nhà sản xuất công bố chỉ mang tính ước tính.",
            Severity.WARNING,
            false,
            Set.of("cpuTdpW", "coolerMaxTdpW"),
            List.of(),
            "TDP {cpuTdpW} W của CPU vượt mức tối đa {coolerMaxTdpW} W của tản nhiệt; cần kiểm tra lại khả năng tản nhiệt.",
            "Cân nhắc chọn tản nhiệt có khả năng làm mát cao hơn.");

    @Override
    public RuleTypeDescriptor descriptor() {
        return DESCRIPTOR;
    }

    @Override
    public Set<String> usedSpecKeys() {
        return Set.of(TDP_W, MAX_TDP_W);
    }

    @Override
    public Map<ProductCategory, Set<String>> usedSpecKeysByCategory() {
        return Map.of(ProductCategory.CPU, Set.of(TDP_W),
                ProductCategory.COOLER, Set.of(MAX_TDP_W));
    }

    @Override
    public List<RuleResult> evaluate(BuildSnapshot snapshot, RuleParameters parameters) {
        Optional<ComponentView> cpu = snapshot.one(ProductCategory.CPU);
        Optional<ComponentView> cooler = snapshot.one(ProductCategory.COOLER);
        if (cpu.isEmpty() || cooler.isEmpty()) {
            return List.of();
        }

        ComponentView processor = cpu.get();
        ComponentView cooling = cooler.get();
        OptionalLong tdp = processor.specs().number(TDP_W);
        OptionalLong maxTdp = cooling.specs().number(MAX_TDP_W);
        List<RuleResult> results = new ArrayList<>(2);
        if (tdp.isEmpty()) {
            results.add(RuleResult.missingData(processor.productId(), processor.name(), TDP_W));
        }
        if (maxTdp.isEmpty()) {
            results.add(RuleResult.missingData(cooling.productId(), cooling.name(), MAX_TDP_W));
        }
        if (tdp.isPresent() && maxTdp.isPresent() && tdp.getAsLong() > maxTdp.getAsLong()) {
            results.add(RuleResult.violation(
                    List.of(processor.productId(), cooling.productId()),
                    Map.of("cpuTdpW", tdp.getAsLong(), "coolerMaxTdpW", maxTdp.getAsLong())));
        }
        return results;
    }
}
