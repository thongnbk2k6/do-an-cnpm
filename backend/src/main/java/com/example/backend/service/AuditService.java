package com.example.backend.service;

import com.example.backend.dto.admin.AuditLogPageResponse;
import com.example.backend.dto.admin.AuditLogResponse;
import com.example.backend.entity.AuditLog;
import com.example.backend.repository.AuditLogRepository;
import com.example.backend.repository.UserRepository;
import java.util.Locale;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * FR-34: ghi lại thao tác quản trị quan trọng (sản phẩm, danh mục, tồn kho, trạng thái đơn, nhân viên).
 * Người thực hiện lấy từ SecurityContext (principal là user id do JwtAuthenticationFilter đặt), nên các service
 * không cần truyền thêm tham số. Bản ghi được lưu trong cùng transaction với thay đổi: rollback thì không có audit.
 */
@Service
public class AuditService {
    private final AuditLogRepository logs;
    private final UserRepository users;

    public AuditService(AuditLogRepository logs, UserRepository users) {
        this.logs = logs;
        this.users = users;
    }

    public void record(String action, String resourceType, Object resourceId, String detail) {
        UUID actor = currentUserId();
        logs.save(new AuditLog(actor == null ? null : users.getReferenceById(actor), action, resourceType,
                resourceId == null ? null : resourceId.toString(), detail));
    }

    @Transactional(readOnly = true)
    public AuditLogPageResponse list(String resourceType, int page, int size) {
        if (page < 0 || size < 1 || size > 100) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid pagination");
        var pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt").and(Sort.by("id")));
        var result = resourceType == null || resourceType.isBlank()
                ? logs.findAllBy(pageable)
                : logs.findByResourceType(resourceType.trim().toUpperCase(Locale.ROOT), pageable);
        return new AuditLogPageResponse(result.getContent().stream().map(AuditLogResponse::from).toList(),
                page, size, result.getTotalElements());
    }

    private static UUID currentUserId() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.getPrincipal() instanceof UUID id ? id : null;
    }
}
