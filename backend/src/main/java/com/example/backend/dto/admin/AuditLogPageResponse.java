package com.example.backend.dto.admin;

import java.util.List;

public record AuditLogPageResponse(List<AuditLogResponse> items, int page, int size, long totalItems) {}
