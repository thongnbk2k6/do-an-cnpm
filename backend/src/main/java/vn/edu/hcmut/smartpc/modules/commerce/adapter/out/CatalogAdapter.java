// Outbound adapter for querying catalog products and updating stock
package vn.edu.hcmut.smartpc.modules.commerce.adapter.out;

import org.springframework.stereotype.Component;
import vn.edu.hcmut.smartpc.modules.commerce.application.port.out.CatalogPort;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class CatalogAdapter implements CatalogPort {
    private final Map<UUID, ProductSnapshot> productStore = new ConcurrentHashMap<>();

    @Override
    public Optional<ProductSnapshot> findProductById(UUID productId) { return Optional.ofNullable(productStore.get(productId)); }

    @Override
    public Map<UUID, ProductSnapshot> findProductsByIds(Set<UUID> productIds) {
        Map<UUID, ProductSnapshot> result = new HashMap<>();
        for (UUID id : productIds) {
            ProductSnapshot snapshot = productStore.get(id);
            if (snapshot != null) result.put(id, snapshot);
        }
        return result;
    }

    @Override
    public synchronized void deductStock(UUID productId, int quantity) {
        ProductSnapshot current = productStore.get(productId);
        if (current == null || !current.active() || current.availableQuantity() < quantity) throw new IllegalStateException("Insufficient stock");
        productStore.put(productId, new ProductSnapshot(current.id(), current.sku(), current.name(), current.price(), current.availableQuantity() - quantity, current.active()));
    }

    public void putProduct(ProductSnapshot product) { productStore.put(product.id(), product); }
    public void clearAll() { productStore.clear(); }
}