// Shopping cart line item holding product reference and quantity
package vn.edu.hcmut.smartpc.modules.commerce.domain;

import java.util.UUID;

public class CartItem {
    private UUID id;
    private Cart cart;
    private UUID productId;
    private Integer quantity;

    public CartItem() {}

    public CartItem(UUID id, Cart cart, UUID productId, Integer quantity) {
        this.id = id;
        this.cart = cart;
        this.productId = productId;
        this.quantity = quantity;
    }

    public void updateQuantity(int newQuantity) {
        if (newQuantity <= 0) {
            throw new IllegalArgumentException("Item quantity must be greater than zero");
        }
        this.quantity = newQuantity;
    }

    public static Builder builder() { return new Builder(); }

    public static class Builder {
        private UUID id;
        private Cart cart;
        private UUID productId;
        private Integer quantity;

        public Builder id(UUID id) { this.id = id; return this; }
        public Builder cart(Cart cart) { this.cart = cart; return this; }
        public Builder productId(UUID productId) { this.productId = productId; return this; }
        public Builder quantity(Integer quantity) { this.quantity = quantity; return this; }

        public CartItem build() {
            return new CartItem(id, cart, productId, quantity);
        }
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public Cart getCart() { return cart; }
    public void setCart(Cart cart) { this.cart = cart; }
    public UUID getProductId() { return productId; }
    public void setProductId(UUID productId) { this.productId = productId; }
    public Integer getQuantity() { return quantity; }
    public void setQuantity(Integer quantity) { this.quantity = quantity; }
}