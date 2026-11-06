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

import static vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.support.SpecKeys.LENGTH_MM;
import static vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.support.SpecKeys.MAX_GPU_LENGTH_MM;

public final class GpuLengthRule implements CompatibilityRule {

    private static final RuleTypeDescriptor DESCRIPTOR = new RuleTypeDescriptor(
            RuleCodes.GPU_LENGTH,
            "Chiều dài card đồ họa và vỏ máy",
            "Chiều dài card đồ họa không được vượt quá giới hạn mà vỏ máy hỗ trợ.",
            Severity.BLOCKING,
            false,
            Set.of("gpuLengthMm", "caseMaxGpuLengthMm"),
            List.of(),
            "Card đồ họa dài {gpuLengthMm} mm, vượt giới hạn {caseMaxGpuLengthMm} mm của vỏ máy.",
            "Chọn card đồ họa ngắn hơn hoặc vỏ máy có khoảng trống lớn hơn.");

    @Override
    public RuleTypeDescriptor descriptor() {
        return DESCRIPTOR;
    }

    @Override
    public Set<String> usedSpecKeys() {
        return Set.of(LENGTH_MM, MAX_GPU_LENGTH_MM);
    }

    @Override
    public Map<ProductCategory, Set<String>> usedSpecKeysByCategory() {
        return Map.of(ProductCategory.GPU, Set.of(LENGTH_MM),
                ProductCategory.CASE, Set.of(MAX_GPU_LENGTH_MM));
    }

    @Override
    public List<RuleResult> evaluate(BuildSnapshot snapshot, RuleParameters parameters) {
        Optional<ComponentView> gpu = snapshot.one(ProductCategory.GPU);
        Optional<ComponentView> pcCase = snapshot.one(ProductCategory.CASE);
        if (gpu.isEmpty() || pcCase.isEmpty()) {
            return List.of();
        }

        ComponentView graphicsCard = gpu.get();
        ComponentView caseView = pcCase.get();
        OptionalLong length = graphicsCard.specs().number(LENGTH_MM);
        OptionalLong maxLength = caseView.specs().number(MAX_GPU_LENGTH_MM);
        List<RuleResult> results = new ArrayList<>(2);
        if (length.isEmpty()) {
            results.add(RuleResult.missingData(graphicsCard.productId(), graphicsCard.name(), LENGTH_MM));
        }
        if (maxLength.isEmpty()) {
            results.add(RuleResult.missingData(caseView.productId(), caseView.name(), MAX_GPU_LENGTH_MM));
        }
        if (length.isPresent() && maxLength.isPresent() && length.getAsLong() > maxLength.getAsLong()) {
            results.add(RuleResult.violation(
                    List.of(graphicsCard.productId(), caseView.productId()),
                    Map.of("gpuLengthMm", length.getAsLong(), "caseMaxGpuLengthMm", maxLength.getAsLong())));
        }
        return results;
    }
}
