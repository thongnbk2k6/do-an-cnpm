package com.example.backend.repository;
import com.example.backend.entity.OrderItem;
import com.example.backend.entity.OrderItemId;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
public interface OrderItemRepository extends JpaRepository<OrderItem, OrderItemId> {
    List<OrderItem> findByOrderIdOrderByLineNoAsc(UUID orderId);
}
