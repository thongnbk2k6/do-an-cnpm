package com.example.backend.repository;

import com.example.backend.entity.AuditLog;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AuditLogRepository extends JpaRepository<AuditLog, UUID> {
    Page<AuditLog> findByUserId(UUID userId, Pageable pageable);

    Page<AuditLog> findByResourceTypeAndResourceId(String resourceType, String resourceId, Pageable pageable);

    /** Trang audit log của owner: nạp sẵn user để hiển thị người thực hiện. */
    @EntityGraph(attributePaths = "user")
    Page<AuditLog> findAllBy(Pageable pageable);

    @EntityGraph(attributePaths = "user")
    Page<AuditLog> findByResourceType(String resourceType, Pageable pageable);
}
