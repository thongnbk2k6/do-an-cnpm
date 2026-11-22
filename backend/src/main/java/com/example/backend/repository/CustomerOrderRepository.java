package com.example.backend.repository;
import com.example.backend.entity.CustomerOrder;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.time.Instant;
import java.util.List;
public interface CustomerOrderRepository extends JpaRepository<CustomerOrder, UUID> {
    Page<CustomerOrder> findByCustomerId(UUID customerId, Pageable pageable);
    @Query("select o.status, count(o), sum(o.total) from CustomerOrder o where o.createdAt >= :start and o.createdAt < :end group by o.status")
    List<Object[]> summarizeByStatus(@Param("start") Instant start, @Param("end") Instant end);
    Optional<CustomerOrder> findByIdAndCustomerId(UUID id, UUID customerId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from CustomerOrder o where o.id = :id")
    Optional<CustomerOrder> findForUpdate(@Param("id") UUID id);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from CustomerOrder o where o.id = :id and o.customer.id = :customerId")
    Optional<CustomerOrder> findOwnedForUpdate(@Param("id") UUID id, @Param("customerId") UUID customerId);
}
