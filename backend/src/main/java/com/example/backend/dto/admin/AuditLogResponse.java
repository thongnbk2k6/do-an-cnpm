package com.example.backend.dto.admin;

import com.example.backend.entity.AuditLog;
import java.time.Instant;
import java.util.UUID;

/** Một dòng audit log; actor là tên người thực hiện (null nếu do hệ thống), target = "resourceType resourceId". */
public record AuditLogResponse(UUID id, Instant at, String actor, String actorEmail, String action,
                               String resourceType, String resourceId, String target, String detail) {
    public static AuditLogResponse from(AuditLog log) {
        var user = log.getUser();
        String target = log.getResourceId() == null ? log.getResourceType() : log.getResourceType() + " " + log.getResourceId();
        return new AuditLogResponse(log.getId(), log.getCreatedAt(),
                user == null ? "Hệ thống" : user.getFullName(), user == null ? null : user.getEmail(),
                log.getAction(), log.getResourceType(), log.getResourceId(), target, log.getDetail());
    }
}
