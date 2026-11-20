package com.example.backend.service;

import java.time.Instant;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.example.backend.entity.OrderStatus;
import com.example.backend.entity.Product;
import com.example.backend.repository.OrderItemRepository;

@Service
public class InventoryService {
    private final OrderItemRepository orderItems;

    public InventoryService(OrderItemRepository orderItems) {
        this.orderItems = orderItems;
    }

    public Map<UUID, Long> reservedQuantities(Collection<UUID> productIds, Instant now) {
        if (productIds.isEmpty()) {
            return Map.of();
        }

        Map<UUID, Long> result = new HashMap<>();
        for (var row : orderItems.sumReservedByProduct(productIds, OrderStatus.PENDING_PAYMENT, now)) {
            result.put(row.getProductId(), row.getReservedQuantity());
        }
        return result;
    }

    public int availableQuantity(Product product, Map<UUID, Long> reserved) {
        long held = reserved.getOrDefault(product.getId(), 0L);
        return (int) Math.max(0L, product.getQuantity() - held);
    }

    public int availableQuantity(Product product, Instant now) {
        return availableQuantity(product, reservedQuantities(List.of(product.getId()), now));
    }
}
