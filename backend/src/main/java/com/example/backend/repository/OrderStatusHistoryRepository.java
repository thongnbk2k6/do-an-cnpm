package com.example.backend.repository;

import com.example.backend.entity.OrderStatus;
import com.example.backend.entity.OrderStatusHistory;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderStatusHistoryRepository extends JpaRepository<OrderStatusHistory, UUID> {
    List<OrderStatusHistory> findByOrderIdOrderByCreatedAtAsc(UUID orderId);

    /** Lần chuyển gần nhất sang một trạng thái, dùng để khôi phục trạng thái khi từ chối yêu cầu hủy. */
    Optional<OrderStatusHistory> findFirstByOrderIdAndNewStatusOrderByCreatedAtDesc(UUID orderId, OrderStatus newStatus);
}
