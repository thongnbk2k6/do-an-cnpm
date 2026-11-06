package vn.edu.hcmut.smartpc.modules.recommendation.domain.model;

import java.util.List;

public record BuildEvaluation(boolean complete, boolean valid, boolean fullyVerified, long totalPriceVnd,
                              Long budgetDifferenceVnd, List<BuildIssue> issues, List<RecommendedBuild.Item> items) {

    public BuildEvaluation {
        issues = issues == null ? List.of() : List.copyOf(issues);
        items = List.copyOf(items);
    }

    public boolean available() {
        return issues.stream().noneMatch(issue -> "AVAILABILITY".equals(issue.kind()));
    }

    public boolean withinBudget() {
        return budgetDifferenceVnd != null && budgetDifferenceVnd >= 0;
    }

    public boolean recommendable(long budgetVnd) {
        return complete && valid && available() && totalPriceVnd <= budgetVnd;
    }

    public List<BuildIssue> blockingIssues() {
        return issues.stream().filter(BuildIssue::blocking).toList();
    }
}
