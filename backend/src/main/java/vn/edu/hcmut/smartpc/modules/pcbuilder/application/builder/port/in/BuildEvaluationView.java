package vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.in;

import java.util.List;
import java.util.Objects;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.builder.model.CompletenessIssue;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.CompatibilityReport;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.ProductCategory;

public record BuildEvaluationView(List<LineEvaluation> lines, long totalPriceVnd, Long budgetDifferenceVnd,
                                 boolean complete, List<ProductCategory> missingCategories, boolean valid,
                                 boolean fullyVerified, CompatibilityReport compatibility,
                                 List<CompletenessIssue> completenessIssues,
                                 List<AvailabilityIssue> availabilityIssues) {

    public BuildEvaluationView {
        lines = List.copyOf(lines);
        missingCategories = List.copyOf(missingCategories);
        Objects.requireNonNull(compatibility, "compatibility");
        completenessIssues = List.copyOf(completenessIssues);
        availabilityIssues = List.copyOf(availabilityIssues);
    }
}
