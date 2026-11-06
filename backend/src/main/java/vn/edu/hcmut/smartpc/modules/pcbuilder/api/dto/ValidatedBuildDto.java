package vn.edu.hcmut.smartpc.modules.pcbuilder.api.dto;

import java.util.List;
import java.util.UUID;

// Kết quả thẩm định cấu hình cho module ngoài (Commerce, Recommendation).
public record ValidatedBuildDto(UUID buildId, boolean complete, boolean valid, boolean fullyVerified,
                                long totalPriceVnd, Long budgetDifferenceVnd, List<BuildLineItemDto> lines,
                                List<IssueDto> issues, List<BuildItemDto> items) {

    public ValidatedBuildDto {
        lines = lines == null ? List.of() : List.copyOf(lines);
        issues = issues == null ? List.of() : List.copyOf(issues);
        items = items == null ? List.of() : List.copyOf(items);
    }

    public ValidatedBuildDto(UUID buildId, boolean complete, boolean valid, boolean fullyVerified,
                             long totalPriceVnd, Long budgetDifferenceVnd, List<BuildLineItemDto> lines,
                             List<IssueDto> issues) {
        this(buildId, complete, valid, fullyVerified, totalPriceVnd, budgetDifferenceVnd, lines, issues, List.of());
    }
}
