package com.example.backend.dto.cart;
import java.util.List;
import java.util.UUID;
public record CartResponse(List<Item> items, long total) {
    public record Item(UUID productId, String name, long price, int quantity, long subtotal, boolean available, int availableQuantity) {}
}
