package com.example.backend.repository;

import com.example.backend.entity.OrderStatus;
import com.example.backend.entity.OrderStatusHistory;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OrderStatusHistoryRepository extends JpaRepository<OrderStatusHistory, UUID> {
    List<OrderStatusHistory> findByOrderIdOrderByCreatedAtAsc(UUID orderId);

    /** Lần chuyển gần nhất sang một trạng thái, dùng để khôi phục trạng thái khi từ chối yêu cầu hủy. */
    Optional<OrderStatusHistory> findFirstByOrderIdAndNewStatusOrderByCreatedAtDesc(UUID orderId, OrderStatus newStatus);

    /**
     * Các lần chính khách hàng (chủ đơn) chuyển đơn sang một trạng thái, mới nhất trước.
     * Dùng cho thông báo admin "khách đã xác nhận nhận hàng"; loại bỏ lần do hệ thống (changedBy null) hay nhân viên.
     */
    @Query("""
            select h from OrderStatusHistory h join fetch h.order o
            where h.newStatus = :status and h.createdAt >= :since
              and h.changedBy.id = o.customer.id
            order by h.createdAt desc
            """)
    List<OrderStatusHistory> findCustomerChangesSince(@Param("status") OrderStatus status,
                                                      @Param("since") Instant since, Pageable pageable);
}
