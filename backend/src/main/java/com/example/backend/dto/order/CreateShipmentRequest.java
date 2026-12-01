package com.example.backend.dto.order;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Tạo hoặc sửa vận đơn. Độ dài khớp cột shipments.carrier / tracking_number. */
public record CreateShipmentRequest(
        @NotBlank @Size(max = 80) String carrier,
        @NotBlank @Size(max = 120) String trackingNumber) {}
