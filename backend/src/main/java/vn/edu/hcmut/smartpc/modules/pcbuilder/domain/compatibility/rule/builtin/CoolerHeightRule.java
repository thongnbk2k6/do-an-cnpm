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

import static vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.support.SpecKeys.HEIGHT_MM;
import static vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.support.SpecKeys.MAX_COOLER_HEIGHT_MM;

public final class CoolerHeightRule implements CompatibilityRule {

    private static final RuleTypeDescriptor DESCRIPTOR = new RuleTypeDescriptor(
            RuleCodes.COOLER_HEIGHT,
            "Cooler and case height",
            "An air cooler must not exceed the maximum cooler height supported by the case.",
            Severity.BLOCKING,
            false,
            Set.of("coolerHeightMm", "caseMaxCoolerHeightMm"),
            List.of(),
            "Cooler height {coolerHeightMm} mm exceeds the case limit of {caseMaxCoolerHeightMm} mm.",
            "Choose a case with more cooler clearance or a shorter cooler.");

    @Override
    public RuleTypeDescriptor descriptor() {
        return DESCRIPTOR;
    }

    @Override
    public Set<String> usedSpecKeys() {
        return Set.of(HEIGHT_MM, MAX_COOLER_HEIGHT_MM);
    }

    @Override
    public Map<ProductCategory, Set<String>> usedSpecKeysByCategory() {
        return Map.of(ProductCategory.COOLER, Set.of(HEIGHT_MM),
                ProductCategory.CASE, Set.of(MAX_COOLER_HEIGHT_MM));
    }

    @Override
    public List<RuleResult> evaluate(BuildSnapshot snapshot, RuleParameters parameters) {
        Optional<ComponentView> cooler = snapshot.one(ProductCategory.COOLER);
        Optional<ComponentView> pcCase = snapshot.one(ProductCategory.CASE);
        if (cooler.isEmpty() || pcCase.isEmpty()) {
            return List.of();
        }

        ComponentView cooling = cooler.get();
        ComponentView caseView = pcCase.get();
        OptionalLong height = cooling.specs().number(HEIGHT_MM);
        OptionalLong maxHeight = caseView.specs().number(MAX_COOLER_HEIGHT_MM);
        List<RuleResult> results = new ArrayList<>(2);
        if (height.isEmpty()) {
            results.add(RuleResult.missingData(cooling.productId(), cooling.name(), HEIGHT_MM));
        }
        if (maxHeight.isEmpty()) {
            results.add(RuleResult.missingData(caseView.productId(), caseView.name(), MAX_COOLER_HEIGHT_MM));
        }
        if (height.isPresent() && maxHeight.isPresent() && height.getAsLong() > maxHeight.getAsLong()) {
            results.add(RuleResult.violation(
                    List.of(cooling.productId(), caseView.productId()),
                    Map.of("coolerHeightMm", height.getAsLong(), "caseMaxCoolerHeightMm", maxHeight.getAsLong())));
        }
        return results;
    }
}
