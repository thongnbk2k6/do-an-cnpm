package vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.out.module;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Component;
import vn.edu.hcmut.smartpc.modules.catalog.api.CatalogProductApi;
import vn.edu.hcmut.smartpc.modules.catalog.api.ProductSnapshot;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.out.ProductCatalogPort;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.out.ProductView;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.ProductCategory;

@Component
public class ProductCatalogModuleGateway implements ProductCatalogPort {

    private final CatalogProductApi catalog;

    public ProductCatalogModuleGateway(CatalogProductApi catalog) {
        this.catalog = catalog;
    }

    @Override
    public List<ProductView> findByIds(Collection<UUID> productIds) {
        return catalog.findByIds(productIds).stream().map(ProductCatalogModuleGateway::toView).toList();
    }

    @Override
    public List<ProductView> findAvailableAlternatives(ProductCategory category, Collection<UUID> excludedProductIds,
                                                       int requiredQuantity, int limit) {
        return catalog.findAvailableAlternatives(category.name(), excludedProductIds, requiredQuantity, limit)
                .stream().map(ProductCatalogModuleGateway::toView).toList();
    }

    private static ProductView toView(ProductSnapshot product) {
        ProductCategory category;
        try {
            category = ProductCategory.valueOf(product.categoryCode());
        } catch (IllegalArgumentException exception) {
            throw new IllegalStateException("Catalog returned an unsupported category code.", exception);
        }
        return new ProductView(product.id(), category, product.name(), product.unitPriceVnd(),
                product.availableQuantity(), product.specs());
    }
}
