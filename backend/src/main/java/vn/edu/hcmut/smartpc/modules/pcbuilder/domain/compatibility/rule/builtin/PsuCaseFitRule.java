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
import java.util.Set;

import static vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.support.SpecKeys.CASE_PSU_FORM_FACTOR;
import static vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.support.SpecKeys.FORM_FACTOR;

public final class PsuCaseFitRule implements CompatibilityRule {

    private static final String PSU_ATX = "ATX";
    private static final String PSU_SFX = "SFX";
    private static final String CASE_ATX_OR_SFX = "ATX_OR_SFX";
    private static final Set<String> PSU_FORMS = Set.of(PSU_ATX, PSU_SFX);
    private static final Set<String> CASE_SUPPORT = Set.of(PSU_ATX, PSU_SFX, CASE_ATX_OR_SFX);

    private static final RuleTypeDescriptor DESCRIPTOR = new RuleTypeDescriptor(
            RuleCodes.PSU_CASE_FIT,
            "PSU and case form factor",
            "The PSU form factor must be supported by the case.",
            Severity.BLOCKING,
            false,
            Set.of("psuFormFactor", "casePsuFormFactor"),
            List.of(),
            "The {psuFormFactor} PSU is not supported by the case, which supports {casePsuFormFactor}.",
            "Choose a PSU form factor supported by the case.");

    @Override
    public RuleTypeDescriptor descriptor() {
        return DESCRIPTOR;
    }

    @Override
    public Set<String> usedSpecKeys() {
        return Set.of(FORM_FACTOR, CASE_PSU_FORM_FACTOR);
    }

    @Override
    public Map<ProductCategory, Set<String>> usedSpecKeysByCategory() {
        return Map.of(ProductCategory.PSU, Set.of(FORM_FACTOR),
                ProductCategory.CASE, Set.of(CASE_PSU_FORM_FACTOR));
    }

    @Override
    public List<RuleResult> evaluate(BuildSnapshot snapshot, RuleParameters parameters) {
        Optional<ComponentView> psu = snapshot.one(ProductCategory.PSU);
        Optional<ComponentView> pcCase = snapshot.one(ProductCategory.CASE);
        if (psu.isEmpty() || pcCase.isEmpty()) {
            return List.of();
        }

        ComponentView powerSupply = psu.get();
        ComponentView caseView = pcCase.get();
        Optional<String> psuForm = powerSupply.specs().text(FORM_FACTOR).filter(PSU_FORMS::contains);
        Optional<String> caseSupport = caseView.specs().text(CASE_PSU_FORM_FACTOR).filter(CASE_SUPPORT::contains);
        List<RuleResult> results = new ArrayList<>(2);
        if (psuForm.isEmpty()) {
            results.add(RuleResult.missingData(powerSupply.productId(), powerSupply.name(), FORM_FACTOR));
        }
        if (caseSupport.isEmpty()) {
            results.add(RuleResult.missingData(caseView.productId(), caseView.name(), CASE_PSU_FORM_FACTOR));
        }
        if (psuForm.isPresent() && caseSupport.isPresent() && !accepts(caseSupport.get(), psuForm.get())) {
            results.add(RuleResult.violation(
                    List.of(powerSupply.productId(), caseView.productId()),
                    Map.of("psuFormFactor", psuForm.get(), "casePsuFormFactor", caseSupport.get())));
        }
        return results;
    }

    private static boolean accepts(String caseSupport, String psuForm) {
        return CASE_ATX_OR_SFX.equals(caseSupport) || caseSupport.equals(psuForm);
    }
}
