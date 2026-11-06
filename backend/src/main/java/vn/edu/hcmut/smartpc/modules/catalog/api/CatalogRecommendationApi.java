package vn.edu.hcmut.smartpc.modules.catalog.api;

import java.util.List;
import java.util.Map;

public interface CatalogRecommendationApi {
    List<ProductSnapshot> findRecommendationCandidates(Map<String, Long> categoryTargets, long budgetVnd,
                                                        int limitPerCategory);
}
