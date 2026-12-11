package com.example.backend.dto.admin;

import jakarta.validation.constraints.NotNull;
import java.util.Set;

/** Danh sách quyền mong muốn trong nhóm cấp được (FLASH_SALE_MANAGE, CRM_MARKETING); quyền khác bị từ chối. */
public record StaffPermissionsRequest(@NotNull Set<@NotNull String> permissions) {}
