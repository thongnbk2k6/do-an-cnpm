// Shopping cart aggregate managing items and live subtotal calculation
package vn.edu.hcmut.smartpc.modules.commerce.domain;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public class Cart {
    private UUID id;
    private UUID customerId;
    private OffsetDateTime updatedAt;
    private List<CartItem> items = new ArrayList<>();

    public Cart() {}

    public Cart(UUID id, UUID customerId, OffsetDateTime updatedAt, List<CartItem> items) {
        this.id = id;
        this.customerId = customerId;
        this.updatedAt = updatedAt;
        this.items = items != null ? items : new ArrayList<>();
    }

    public void addItem(UUID productId, int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity to add must be greater than zero");
        }
        Optional<CartItem> existingItem = items.stream()
                .filter(item -> item.getProductId().equals(productId))
                .findFirst();

        if (existingItem.isPresent()) {
            CartItem item = existingItem.get();
            item.updateQuantity(item.getQuantity() + quantity);
        } else {
            CartItem newItem = CartItem.builder()
                    .id(UUID.randomUUID())
                    .cart(this)
                    .productId(productId)
                    .quantity(quantity)
                    .build();
            items.add(newItem);
        }
        this.updatedAt = OffsetDateTime.now();
    }

    public void updateItemQuantity(UUID itemId, int quantity) {
        CartItem item = items.stream()
                .filter(i -> i.getId().equals(itemId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Cart item not found: " + itemId));
        item.updateQuantity(quantity);
        this.updatedAt = OffsetDateTime.now();
    }

    public void removeItem(UUID itemId) {
        boolean removed = items.removeIf(item -> item.getId().equals(itemId));
        if (!removed) {
            throw new IllegalArgumentException("Cart item not found: " + itemId);
        }
        this.updatedAt = OffsetDateTime.now();
    }

    public void clear() {
        items.clear();
        this.updatedAt = OffsetDateTime.now();
    }

    public BigDecimal calculateSubtotal(Map<UUID, BigDecimal> currentProductPrices) {
        BigDecimal subtotal = BigDecimal.ZERO;
        for (CartItem item : items) {
            BigDecimal price = currentProductPrices.getOrDefault(item.getProductId(), BigDecimal.ZERO);
            subtotal = subtotal.add(price.multiply(BigDecimal.valueOf(item.getQuantity())));
        }
        return subtotal;
    }

    public static Builder builder() { return new Builder(); }

    public static class Builder {
        private UUID id;
        private UUID customerId;
        private OffsetDateTime updatedAt;
        private List<CartItem> items = new ArrayList<>();

        public Builder id(UUID id) { this.id = id; return this; }
        public Builder customerId(UUID customerId) { this.customerId = customerId; return this; }
        public Builder updatedAt(OffsetDateTime updatedAt) { this.updatedAt = updatedAt; return this; }
        public Builder items(List<CartItem> items) { this.items = items; return this; }

        public Cart build() {
            return new Cart(id, customerId, updatedAt, items);
        }
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getCustomerId() { return customerId; }
    public void setCustomerId(UUID customerId) { this.customerId = customerId; }
    public OffsetDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(OffsetDateTime updatedAt) { this.updatedAt = updatedAt; }
    public List<CartItem> getItems() { return items; }
    public void setItems(List<CartItem> items) { this.items = items; }
}