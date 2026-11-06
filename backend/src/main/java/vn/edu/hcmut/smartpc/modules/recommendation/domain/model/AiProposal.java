package vn.edu.hcmut.smartpc.modules.recommendation.domain.model;

import java.util.HashSet;
import java.util.EnumMap;
import java.util.Map;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

public record AiProposal(List<Candidate> candidates) {

    public static final int MAX_CANDIDATES = 3;
    public static final int MAX_LINES = 16;
    public static final int MIN_QUANTITY = 1;
    public static final int MAX_QUANTITY = 8;
    public static final int MAX_EXPLANATION_LENGTH = 1000;

    public AiProposal {
        Objects.requireNonNull(candidates, "candidates");
        candidates = List.copyOf(candidates);
    }

    public record Candidate(String explanation, List<CandidateLine> lines) {

        public Candidate {
            String text = explanation == null ? "" : explanation.strip();
            explanation = text.length() > MAX_EXPLANATION_LENGTH ? text.substring(0, MAX_EXPLANATION_LENGTH) : text;
            Objects.requireNonNull(lines, "lines");
            lines = List.copyOf(lines);
        }
    }

    public void validateAgainst(CandidatePool pool) {
        Objects.requireNonNull(pool, "pool");
        if (candidates.isEmpty()) {
            throw invalid("AI returned no candidates");
        }
        if (candidates.size() > MAX_CANDIDATES) {
            throw invalid("AI returned more than " + MAX_CANDIDATES + " candidates");
        }
        for (Candidate candidate : candidates) {
            validateCandidate(candidate, pool);
        }
    }

    private static void validateCandidate(Candidate candidate, CandidatePool pool) {
        if (candidate.lines().isEmpty() || candidate.lines().size() > MAX_LINES) {
            throw invalid("Invalid candidate line count");
        }
        Set<UUID> seen = new HashSet<>();
        Map<ProductCategory, Integer> quantities = new EnumMap<>(ProductCategory.class);
        for (CandidateLine line : candidate.lines()) {
            if (line.quantity() < MIN_QUANTITY || line.quantity() > MAX_QUANTITY) {
                throw invalid("Component quantity must be within 1..8");
            }
            ProductCategory expected = pool.find(line.productId())
                    .orElseThrow(() -> invalid("Product is outside the candidate pool"))
                    .category();
            if (expected != line.category()) {
                throw invalid("Component category does not match the product");
            }
            if (!seen.add(line.productId())) {
                throw invalid("Duplicate product in the candidate");
            }
            if (line.quantity() > pool.find(line.productId()).orElseThrow().availableQuantity()) {
                throw invalid("The requested quantity exceeds available stock");
            }
            int total = quantities.merge(line.category(), line.quantity(), Integer::sum);
            if (total > (line.category().singleSlot() ? 1 : MAX_QUANTITY)) {
                throw invalid("The candidate has an invalid category quantity");
            }
        }
    }

    private static InvalidAiOutputException invalid(String message) {
        return new InvalidAiOutputException(message);
    }
}
