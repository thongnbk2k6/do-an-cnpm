package vn.edu.hcmut.smartpc.modules.recommendation.domain.model;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.error.DomainException;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.error.FieldIssue;

public record Constraints(Long budgetVnd, UseCase useCase, String resolution,
                          List<String> preferredBrands, List<ProductCategory> priorities) {

    public static final long MIN_BUDGET_VND = 1L;
    public static final long MAX_BUDGET_VND = 1_000_000_000L;
    public static final int MAX_BRANDS = 5;
    public static final int MAX_PRIORITIES = 8;
    public static final int MAX_RESOLUTION_LENGTH = 40;
    public static final int MAX_BRAND_LENGTH = 40;

    public Constraints {
        List<FieldIssue> issues = new ArrayList<>();
        if (budgetVnd != null && (budgetVnd < MIN_BUDGET_VND || budgetVnd > MAX_BUDGET_VND)) {
            issues.add(new FieldIssue("budgetVnd", "Budget must be within 1..1000000000 VND"));
        }
        resolution = normalizeResolution(resolution, issues);
        preferredBrands = normalizeBrands(preferredBrands, issues);
        priorities = normalizePriorities(priorities, issues);
        if (!issues.isEmpty()) {
            throw new DomainException(RecommendationErrorCode.RECOMMENDATION_INVALID_INPUT,
                    "Invalid constraints", Map.of(), issues);
        }
    }

    public static Constraints empty() {
        return new Constraints(null, null, null, List.of(), List.of());
    }

    public List<String> missingCritical() {
        return budgetVnd == null ? List.of("budgetVnd") : List.of();
    }

    public Constraints requireBudget() {
        if (budgetVnd == null) {
            throw new DomainException(RecommendationErrorCode.RECOMMENDATION_CONSTRAINT_MISSING,
                    "Budget is required before recommending a build",
                    Map.<String, Object>of("missing", List.of("budgetVnd")));
        }
        return this;
    }

    private static String normalizeResolution(String raw, List<FieldIssue> issues) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String value = raw.strip();
        if (value.length() > MAX_RESOLUTION_LENGTH) {
            issues.add(new FieldIssue("resolution", "Maximum resolution length: " + MAX_RESOLUTION_LENGTH + " characters"));
        }
        return value;
    }

    private static List<String> normalizeBrands(List<String> raw, List<FieldIssue> issues) {
        if (raw == null) {
            return List.of();
        }
        LinkedHashSet<String> brands = new LinkedHashSet<>();
        for (String brand : raw) {
            if (brand == null || brand.isBlank()) {
                issues.add(new FieldIssue("preferredBrands", "Brand must not be blank"));
                continue;
            }
            String value = brand.strip();
            if (value.length() > MAX_BRAND_LENGTH) {
                issues.add(new FieldIssue("preferredBrands", "Maximum brand length: " + MAX_BRAND_LENGTH + " characters"));
            }
            brands.add(value);
        }
        if (brands.size() > MAX_BRANDS) {
            issues.add(new FieldIssue("preferredBrands", "Maximum " + MAX_BRANDS + " brands"));
        }
        return List.copyOf(brands);
    }

    private static List<ProductCategory> normalizePriorities(List<ProductCategory> raw, List<FieldIssue> issues) {
        if (raw == null) {
            return List.of();
        }
        LinkedHashSet<ProductCategory> categories = new LinkedHashSet<>();
        for (ProductCategory category : raw) {
            if (category == null) {
                issues.add(new FieldIssue("priorities", "Priority category must not be null"));
                continue;
            }
            if (!CandidatePool.CATEGORIES.contains(category)) {
                issues.add(new FieldIssue("priorities", "Priority category is not supported for PC recommendations"));
                continue;
            }
            categories.add(category);
        }
        if (categories.size() > MAX_PRIORITIES) {
            issues.add(new FieldIssue("priorities", "Maximum " + MAX_PRIORITIES + " priority categories"));
        }
        return List.copyOf(categories);
    }
}
