package vn.edu.hcmut.smartpc.modules.pcbuilder.domain.builder.model;

import java.util.List;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.ProductCategory;

public record CompletenessResult(boolean complete, List<ProductCategory> missingCategories,
                                 List<CompletenessIssue> issues) {

    public CompletenessResult {
        missingCategories = List.copyOf(missingCategories);
        issues = List.copyOf(issues);
    }

    public boolean hasMissingData() {
        return issues.stream().anyMatch(issue -> issue.kind().equals("MISSING_DATA"));
    }
}
