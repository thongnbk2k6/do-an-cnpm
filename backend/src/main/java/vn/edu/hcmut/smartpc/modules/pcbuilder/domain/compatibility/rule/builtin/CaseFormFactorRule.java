package vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.builtin;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.BuildSnapshot;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.ComponentView;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.Severity;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.CompatibilityRule;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.RuleParameters;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.RuleResult;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.RuleTypeDescriptor;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.support.FormFactor;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.ProductCategory;

import static vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.support.SpecKeys.FORM_FACTOR;
import static vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.support.SpecKeys.MAX_MOTHERBOARD_FORM_FACTOR;

public final class CaseFormFactorRule implements CompatibilityRule {
    
    private static final RuleTypeDescriptor DESCRIPTOR = new RuleTypeDescriptor(
            RuleCodes.CASE_FORM_FACTOR,
            "Motherboard and case form factor",
            "The motherboard must not exceed the maximum form factor supported by the case.",
            Severity.BLOCKING,
            true,
            Set.of("boardFormFactor", "caseMaxFormFactor"),
            List.of(),
            "Motherboard {boardFormFactor} exceeds the maximum form factor {caseMaxFormFactor} supported by the case.",
            "Choose a case that supports the selected motherboard form factor, or choose a smaller motherboard.");

    @Override 
    public RuleTypeDescriptor descriptor() {
        return DESCRIPTOR;
    }

    @Override 
    public Set<String> usedSpecKeys() {
        return Set.of(FORM_FACTOR, MAX_MOTHERBOARD_FORM_FACTOR);
    }

    @Override
    public Map<ProductCategory, Set<String>> usedSpecKeysByCategory() {
        return Map.of(ProductCategory.MOTHERBOARD, Set.of(FORM_FACTOR),
                ProductCategory.CASE, Set.of(MAX_MOTHERBOARD_FORM_FACTOR));
    }

    @Override 
    public List<RuleResult> evaluate(BuildSnapshot snapshot, RuleParameters parameters) {
        Objects.requireNonNull(snapshot, "snapshot");
        Objects.requireNonNull(parameters, "parameters");

        ComponentView mb = snapshot.one(ProductCategory.MOTHERBOARD).orElse(null);
        ComponentView pcCase = snapshot.one(ProductCategory.CASE).orElse(null);
        if (mb == null || pcCase == null) return List.of();

        List<RuleResult> results = new ArrayList<>();
        Optional<FormFactor> mbFf = mb.specs().text(FORM_FACTOR).flatMap(FormFactor::parse);
        Optional<FormFactor> caseMax = pcCase.specs().text(MAX_MOTHERBOARD_FORM_FACTOR).flatMap(FormFactor::parse);

        if (mbFf.isEmpty()) {
            results.add(RuleResult.missingData(mb.productId(), mb.name(), FORM_FACTOR));
        }
        if (caseMax.isEmpty()) {
            results.add(RuleResult.missingData(pcCase.productId(), pcCase.name(), MAX_MOTHERBOARD_FORM_FACTOR));
        }
        if (mbFf.isPresent() && caseMax.isPresent() && !mbFf.get().fitsIn(caseMax.get())) {
            results.add(RuleResult.violation(List.of(pcCase.productId(), mb.productId()), 
                    Map.of("boardFormFactor", mbFf.get().name(), "caseMaxFormFactor", caseMax.get().name())));
        }

        return results;
    }
}
