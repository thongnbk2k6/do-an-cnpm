package com.example.backend.repository;

import com.example.backend.entity.EmailOutbox;
import com.example.backend.entity.EmailStatus;
import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface EmailOutboxRepository extends JpaRepository<EmailOutbox, UUID> {

    /** enqueue(): đã có email cùng khóa chống trùng chưa. */
    boolean existsByDedupeKey(String dedupeKey);

    /** EmailDispatchJob: id các email đến hạn gửi, cũ nhất trước (dùng index email_outbox_due_idx). */
    @Query("""
            select e.id from EmailOutbox e
            where e.status = :status and e.scheduledAt <= :now
            order by e.scheduledAt asc, e.id asc
            """)
    List<UUID> findDueIds(@Param("status") EmailStatus status, @Param("now") Instant now, Pageable pageable);

    /** EmailOutboxProcessor: khóa dòng khi xử lý, để 2 lần chạy job không gửi trùng một email. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from EmailOutbox e where e.id = :id")
    Optional<EmailOutbox> findForUpdate(@Param("id") UUID id);

    /** Hồ sơ 360°: email marketing / thông báo của một khách, mới nhất trước. */
    List<EmailOutbox> findByCustomerIdAndKindInOrderByCreatedAtDesc(UUID customerId, Collection<String> kinds,
                                                                    Pageable pageable);
}
