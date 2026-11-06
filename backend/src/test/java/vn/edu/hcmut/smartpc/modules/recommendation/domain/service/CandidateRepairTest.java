package vn.edu.hcmut.smartpc.modules.recommendation.domain.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static vn.edu.hcmut.smartpc.modules.recommendation.support.RecommendationTestSupport.catalog;
import static vn.edu.hcmut.smartpc.modules.recommendation.support.RecommendationTestSupport.completeLines;
import static vn.edu.hcmut.smartpc.modules.recommendation.support.RecommendationTestSupport.id;
import static vn.edu.hcmut.smartpc.modules.recommendation.support.RecommendationTestSupport.product;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.model.BuildIssue;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.model.CandidateLine;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.model.CandidatePool;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.model.PoolProduct;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.model.ProductCategory;

class CandidateRepairTest {

    private static final long BUDGET = 30_000_000L;

    private static BuildIssue blocking(int productId) {
        return new BuildIssue("COMPATIBILITY", BuildIssue.BLOCKING, "X", List.of(id(productId)), "m", "a");
    }

    @Test
    void rejectedAndAlreadyUsedProductsAreNeverChosen() {
        List<PoolProduct> products = new java.util.ArrayList<>(catalog());
        products.add(product(302, ProductCategory.MEMORY, 3_000_000L, 2, true));
        products.add(product(303, ProductCategory.MEMORY, 2_000_000L, 2, true));
        products.add(product(304, ProductCategory.MEMORY, 800_000L, 2, true));
        CandidatePool pool = CandidatePool.of(products, BUDGET);
        List<CandidateLine> lines = List.of(new CandidateLine(ProductCategory.MEMORY, id(301), 1),
                new CandidateLine(ProductCategory.MEMORY, id(302), 1));
        var step = CandidateRepair.repair(lines, List.of(blocking(301)), pool, BUDGET,
                Set.of(id(303))).orElseThrow();
        assertEquals(id(304), step.lines().get(0).productId());
        assertEquals(lines.get(1), step.lines().get(1));
    }

    @Test
    void preferAffordableReplacementOverMoreExpensiveOne() {
        List<PoolProduct> products = new java.util.ArrayList<>(catalog());
        products.add(product(103, ProductCategory.CPU, 25_000_000L, 2, true));
        products.add(product(104, ProductCategory.CPU, 2_000_000L, 2, true));
        CandidatePool pool = CandidatePool.of(products, BUDGET);
        List<CandidateLine> lines = completeLines();
        CandidateRepair.Step step = CandidateRepair.repair(lines, List.of(blocking(101)), pool, BUDGET, Set.of())
                .orElseThrow();
        assertEquals(id(104), step.lines().get(0).productId());
    }

    @Test
    void stockWarningsAreRepairedWithoutChoosingAnInsufficientReplacement() {
        List<PoolProduct> products = new java.util.ArrayList<>(catalog());
        products.add(product(302, ProductCategory.MEMORY, 1_200_000L, 1, true));
        products.add(product(303, ProductCategory.MEMORY, 800_000L, 2, true));
        CandidatePool pool = CandidatePool.of(products, BUDGET);
        BuildIssue unavailable = new BuildIssue("AVAILABILITY", "WARNING", "INSUFFICIENT", List.of(id(301)),
                "Insufficient stock", "Choose another product");
        var step = CandidateRepair.repair(List.of(new CandidateLine(ProductCategory.MEMORY, id(301), 2)),
                List.of(unavailable), pool, BUDGET, Set.of()).orElseThrow();
        assertEquals(id(303), step.lines().get(0).productId());
        assertEquals(2, step.lines().get(0).quantity());
    }
}
