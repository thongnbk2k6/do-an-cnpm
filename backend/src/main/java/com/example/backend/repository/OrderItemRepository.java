package com.example.backend.repository;
import com.example.backend.entity.OrderItem;
import com.example.backend.entity.OrderItemId;
import com.example.backend.entity.OrderStatus;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
public interface OrderItemRepository extends JpaRepository<OrderItem, OrderItemId> {
    List<OrderItem> findByOrderIdOrderByLineNoAsc(UUID orderId);

    List<OrderItem> findByOrderId(UUID orderId);

    interface ReservedQuantity {
        UUID getProductId();
        Long getReservedQuantity();
    }

    @Query("""
            select i.product.id as productId,
                sum(i.quantity) as reservedQuantity
            from OrderItem i
            join i.order o
            where i.product.id in :productIds
            and o.status = :status
            and o.reservedUntil > :now
            group by i.product.id
            """)
    List<ReservedQuantity> sumReservedByProduct(
            @Param("productIds") Collection<UUID> productIds,
            @Param("status") OrderStatus status,
            @Param("now") Instant now);
}
