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
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.support.MessageCatalog;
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
                            List.of(cpuId), "Chưa có thông tin CPU có kèm tản nhiệt hay không.",
                            "Bổ sung thông tin CPU có kèm tản nhiệt hay không trong danh mục sản phẩm."));
                } else {
                    issues.add(new CompletenessIssue("MISSING_CRITICAL_DATA", Severity.BLOCKING, COOLER_INCLUDED,
                            List.of(cpuId), "Chưa có thông tin CPU có kèm tản nhiệt hay không và cấu hình chưa chọn tản nhiệt.",
                            "Bổ sung tản nhiệt hoặc cập nhật thông tin tản nhiệt đi kèm CPU."));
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
                "Cấu hình còn thiếu linh kiện bắt buộc: " + MessageCatalog.categoryName(category) + ".",
                "Bổ sung " + MessageCatalog.categoryName(category) + " cho cấu hình.");
    }
}
