package vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.out;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.ProductCategory;

public interface ProductCatalogPort {

    List<ProductView> findByIds(Collection<UUID> productIds);

    List<ProductView> findAvailableAlternatives(ProductCategory category, Collection<UUID> excludedProductIds,
                                                int requiredQuantity, int limit);
}
