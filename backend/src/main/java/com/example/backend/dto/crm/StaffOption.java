package com.example.backend.dto.crm;

import java.util.UUID;

/** Nhân viên có thể được giao phụ trách khách. */
public record StaffOption(UUID id, String fullName, String role) {}
