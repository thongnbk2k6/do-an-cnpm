// Outbound port to query product data via Catalog boundary
package vn.edu.hcmut.smartpc.modules.commerce.application.port.out;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public interface CatalogPort {
    record ProductSnapshot(UUID id, String sku, String name, BigDecimal price, int availableQuantity, boolean active) {}
    Optional<ProductSnapshot> findProductById(UUID productId);
    Map<UUID, ProductSnapshot> findProductsByIds(Set<UUID> productIds);
    void deductStock(UUID productId, int quantity);
}