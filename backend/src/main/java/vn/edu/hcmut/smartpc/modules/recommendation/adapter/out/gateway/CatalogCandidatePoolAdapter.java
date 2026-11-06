package vn.edu.hcmut.smartpc.modules.recommendation.adapter.out.gateway;

import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.stereotype.Component;
import vn.edu.hcmut.smartpc.modules.catalog.api.CatalogRecommendationApi;
import vn.edu.hcmut.smartpc.modules.recommendation.application.port.out.CandidatePoolPort;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.model.CandidatePool;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.model.PoolProduct;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.model.ProductCategory;

@Component
public class CatalogCandidatePoolAdapter implements CandidatePoolPort {
    private final CatalogRecommendationApi catalog;

    public CatalogCandidatePoolAdapter(CatalogRecommendationApi catalog) {
        this.catalog = catalog;
    }

    @Override
    public List<PoolProduct> loadProducts(long budgetVnd) {
        Map<String, Long> targets = new LinkedHashMap<>();
        CandidatePool.targetPrices(budgetVnd).forEach((category, price) -> targets.put(category.name(), price));
        return catalog.findRecommendationCandidates(targets, budgetVnd, CandidatePool.MAX_PER_CATEGORY).stream()
                .map(product -> new PoolProduct(product.id(), ProductCategory.valueOf(product.categoryCode()),
                        product.name(), product.unitPriceVnd(), true, product.availableQuantity(),
                        product.specs(), product.brand())).toList();
    }
}
