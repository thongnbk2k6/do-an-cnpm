package vn.edu.hcmut.smartpc.modules.catalog.api;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface CatalogProductApi {

    List<ProductSnapshot> findByIds(Collection<UUID> productIds);

    List<ProductSnapshot> findAvailableAlternatives(String categoryCode, Collection<UUID> excludedProductIds,
                                                    int requiredQuantity, int limit);
}
