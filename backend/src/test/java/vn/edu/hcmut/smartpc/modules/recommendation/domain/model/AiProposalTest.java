package vn.edu.hcmut.smartpc.modules.recommendation.domain.model;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static vn.edu.hcmut.smartpc.modules.recommendation.support.RecommendationTestSupport.candidate;
import static vn.edu.hcmut.smartpc.modules.recommendation.support.RecommendationTestSupport.catalog;
import static vn.edu.hcmut.smartpc.modules.recommendation.support.RecommendationTestSupport.completeLines;
import static vn.edu.hcmut.smartpc.modules.recommendation.support.RecommendationTestSupport.id;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class AiProposalTest {

    private static final CandidatePool POOL = CandidatePool.of(catalog(), 30_000_000L);

    @Test
    void emptyOrTooManyCandidatesIsInvalid() {
        assertThrows(InvalidAiOutputException.class, () -> new AiProposal(List.of()).validateAgainst(POOL));
        List<AiProposal.Candidate> four = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            four.add(candidate("c", completeLines()));
        }
        assertThrows(InvalidAiOutputException.class, () -> new AiProposal(four).validateAgainst(POOL));
    }

    @Test
    void categoryMismatchIsInvalid() {
        List<CandidateLine> lines = List.of(new CandidateLine(ProductCategory.GPU, id(101), 1));
        assertThrows(InvalidAiOutputException.class,
                () -> new AiProposal(List.of(candidate("x", lines))).validateAgainst(POOL));
    }

    @Test
    void invalidCompositionDuplicateLinesAndUnavailableQuantitiesAreRejected() {
        PoolProduct cpu = new PoolProduct(id(102), ProductCategory.CPU, "Second CPU", 1_000_000L, true, 10, java.util.Map.of());
        PoolProduct memory = new PoolProduct(id(302), ProductCategory.MEMORY, "Second RAM", 1_000_000L, true, 10, java.util.Map.of());
        List<PoolProduct> products = new ArrayList<>(catalog());
        products.addAll(List.of(cpu, memory));
        CandidatePool pool = CandidatePool.of(products, 30_000_000L);
        for (List<CandidateLine> lines : List.of(
                List.of(new CandidateLine(ProductCategory.MEMORY, id(301), 0)),
                List.of(new CandidateLine(ProductCategory.MEMORY, id(302), 9)),
                List.of(new CandidateLine(ProductCategory.MEMORY, id(301), 1), new CandidateLine(ProductCategory.MEMORY, id(301), 1)),
                List.of(new CandidateLine(ProductCategory.CPU, id(101), 2)),
                List.of(new CandidateLine(ProductCategory.CPU, id(101), 1), new CandidateLine(ProductCategory.CPU, id(102), 1)),
                List.of(new CandidateLine(ProductCategory.MEMORY, id(301), 6)),
                List.of(new CandidateLine(ProductCategory.MEMORY, id(301), 5), new CandidateLine(ProductCategory.MEMORY, id(302), 4)))) {
            assertThrows(InvalidAiOutputException.class,
                    () -> new AiProposal(List.of(candidate("Invalid candidate", lines))).validateAgainst(pool),
                    "Invalid composition must be rejected: " + lines);
        }
    }
}
