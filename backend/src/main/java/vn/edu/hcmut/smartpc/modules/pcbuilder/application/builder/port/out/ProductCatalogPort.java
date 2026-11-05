package vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.out;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.ProductCategory;

// Cổng truy vấn thông tin sản phẩm và tồn kho từ Catalog.
public interface ProductCatalogPort {

    List<ProductView> findByIds(Collection<UUID> productIds);

    List<ProductView> findAvailableAlternatives(ProductCategory category, Collection<UUID> excludedProductIds,
                                                int requiredQuantity, int limit);

    default List<ProductView> findByCategory(ProductCategory category) {
        return findAvailableAlternatives(category, List.of(), 1, 100);
    }
}
