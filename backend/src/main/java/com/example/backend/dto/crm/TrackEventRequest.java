package com.example.backend.dto.crm;

import com.example.backend.entity.CrmEventType;
import jakarta.validation.constraints.*;
import java.util.UUID;

/** Event do frontend gửi. type chỉ được VIEWED / ENGAGED (service kiểm tra). */
public record TrackEventRequest(
        @NotNull UUID productId,
        @NotNull CrmEventType type,
        @Min(0) @Max(86_400) Integer dwellSeconds) {}
