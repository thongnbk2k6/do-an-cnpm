package com.example.backend.dto.crm;

import java.util.UUID;

/** Frontend dùng để ẩn/hiện menu CRM. */
public record CrmAccessResponse(boolean crm, UUID staffId) {}
