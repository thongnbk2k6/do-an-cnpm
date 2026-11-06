package vn.edu.hcmut.smartpc.modules.pcbuilder.domain.builder.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.builder.model.BuildComposition;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.builder.model.BuildItem;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.builder.model.CompletenessIssue;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.builder.model.CompletenessResult;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.ProductCategory;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.Severity;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.SpecValues;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.support.SpecKeys;

public final class BuildCompletenessEvaluator {

    private static final String COOLER_INCLUDED = "cooler_included";

    public CompletenessResult evaluate(BuildComposition composition, Map<UUID, Map<String, String>> specsByProduct) {
        List<ProductCategory> missing = new ArrayList<>(composition.missingMandatoryCategories());
        List<CompletenessIssue> issues = new ArrayList<>();
        for (ProductCategory category : missing) {
            issues.add(missingCategory(category));
        }
        boolean complete = missing.isEmpty();

        Optional<BuildItem> cpu = composition.itemsOf(ProductCategory.CPU).stream().findFirst();
        if (cpu.isPresent()) {
            UUID cpuId = cpu.get().productId();
            SpecValues cpuSpecs = SpecValues.of(specsByProduct.get(cpuId));
            if (!composition.contains(ProductCategory.GPU)
                    && cpuSpecs.bool(SpecKeys.INTEGRATED_GPU).filter(integrated -> !integrated).isPresent()) {
                missing.add(ProductCategory.GPU);
                issues.add(missingCategory(ProductCategory.GPU));
                complete = false;
            }
            Optional<Boolean> includesCooler = cpuSpecs.bool(COOLER_INCLUDED);
            if (includesCooler.isEmpty()) {
                if (composition.contains(ProductCategory.COOLER)) {
                    issues.add(new CompletenessIssue("MISSING_DATA", Severity.WARNING, COOLER_INCLUDED,
                            List.of(cpuId), "CPU cooler inclusion is unknown.",
                            "Add the cooler_included specification to the CPU."));
                } else {
                    issues.add(new CompletenessIssue("MISSING_CRITICAL_DATA", Severity.BLOCKING, COOLER_INCLUDED,
                            List.of(cpuId), "CPU cooler inclusion is unknown and no cooler is selected.",
                            "Add a cooler or provide the CPU cooler_included specification."));
                    complete = false;
                }
            } else if (!includesCooler.get() && !composition.contains(ProductCategory.COOLER)) {
                missing.add(ProductCategory.COOLER);
                issues.add(missingCategory(ProductCategory.COOLER));
                complete = false;
            }
        }
        return new CompletenessResult(complete, missing, issues);
    }

    private static CompletenessIssue missingCategory(ProductCategory category) {
        return new CompletenessIssue("MISSING_CATEGORY", Severity.BLOCKING, category.name(), List.of(),
                "Required component is missing: " + category.name() + ".",
                "Add a product in the " + category.name() + " category.");
    }
}
