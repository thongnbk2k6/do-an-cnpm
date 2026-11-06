package vn.edu.hcmut.smartpc.modules.recommendation.domain.model;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static vn.edu.hcmut.smartpc.modules.recommendation.support.RecommendationTestSupport.catalog;
import static vn.edu.hcmut.smartpc.modules.recommendation.support.RecommendationTestSupport.id;
import static vn.edu.hcmut.smartpc.modules.recommendation.support.RecommendationTestSupport.product;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class CandidatePoolTest {

    @Test
    void poolOnlyExposesPurchasablePcComponentsWithinBudget() {
        List<PoolProduct> products = new ArrayList<>(catalog());
        products.add(product(904, ProductCategory.CPU, 31_000_000L, 3, true));
        CandidatePool pool = CandidatePool.of(products, 30_000_000L);
        assertFalse(pool.contains(id(901)));
        assertFalse(pool.contains(id(902)));
        assertFalse(pool.contains(id(903)));
        assertFalse(pool.contains(id(904)));
        assertTrue(pool.contains(id(101)));
        assertTrue(pool.products(ProductCategory.ACCESSORY).isEmpty());
    }

}
