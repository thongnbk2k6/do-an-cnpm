package vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.inbound.web;

import java.util.ArrayList;
import java.util.List;
import vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.inbound.web.dto.BuildAlternativesResponse;
import vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.inbound.web.dto.BuildEvaluationResponse;
import vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.inbound.web.dto.BuildLineRequest;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.in.AlternativeEvaluationView;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.in.AvailabilityIssue;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.in.BuildEvaluationView;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.in.BuildLine;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.builder.model.CompletenessIssue;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.Finding;

public final class BuildWebMapper {

    private BuildWebMapper() {
    }

    public static List<BuildLine> toLines(List<BuildLineRequest> lines) {
        return lines.stream().map(BuildLineRequest::toLine).toList();
    }

    public static BuildEvaluationResponse toResponse(BuildEvaluationView view) {
        List<BuildEvaluationResponse.LineResponse> lines = view.lines().stream()
                .map(line -> new BuildEvaluationResponse.LineResponse(line.productId(), line.category(), line.name(),
                        line.unitPriceVnd(), line.quantity(), line.lineTotalVnd(), line.available()))
                .toList();
        List<BuildEvaluationResponse.IssueResponse> issues = new ArrayList<>();
        view.compatibility().findings().forEach(finding -> issues.add(toIssue(finding)));
        view.completenessIssues().forEach(issue -> issues.add(toIssue(issue)));
        view.availabilityIssues().forEach(issue -> issues.add(toIssue(issue)));
        var power = view.compatibility().power();
        return new BuildEvaluationResponse(lines, view.totalPriceVnd(), view.budgetDifferenceVnd(), view.complete(),
                view.valid(), view.fullyVerified(), view.missingCategories(),
                new BuildEvaluationResponse.PowerResponse(power.sustainedLoadW(), power.requiredPsuW(), power.psuW()),
                issues);
    }

    public static BuildAlternativesResponse toAlternatives(List<AlternativeEvaluationView> alternatives) {
        return new BuildAlternativesResponse(alternatives.stream().map(alternative -> {
            var product = alternative.product();
            return new BuildAlternativesResponse.AlternativeResponse(product.id(), product.category(), product.name(),
                    product.unitPriceVnd(), product.availableQuantity(), toResponse(alternative.evaluation()));
        }).toList());
    }

    private static BuildEvaluationResponse.IssueResponse toIssue(Finding finding) {
        return new BuildEvaluationResponse.IssueResponse(finding.kind().name(), finding.severity().name(),
                finding.ruleCode(), finding.productIds(), finding.message(), finding.suggestedAction());
    }

    private static BuildEvaluationResponse.IssueResponse toIssue(CompletenessIssue issue) {
        return new BuildEvaluationResponse.IssueResponse(issue.kind(), issue.severity().name(), issue.code(),
                issue.productIds(), issue.message(), issue.suggestedAction());
    }

    private static BuildEvaluationResponse.IssueResponse toIssue(AvailabilityIssue issue) {
        return new BuildEvaluationResponse.IssueResponse("AVAILABILITY", "WARNING", issue.reason(),
                List.of(issue.productId()), issue.message(), issue.suggestedAction());
    }
}
