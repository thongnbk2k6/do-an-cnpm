package com.example.backend.dto.crm;

import java.util.UUID;

/** staffId = null để bỏ phân công. */
public record AssignStaffRequest(UUID staffId) {}
