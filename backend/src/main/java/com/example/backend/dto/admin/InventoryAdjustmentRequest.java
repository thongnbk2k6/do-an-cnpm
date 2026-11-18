package com.example.backend.dto.admin;
import jakarta.validation.constraints.*;
public record InventoryAdjustmentRequest(@NotNull Integer change, @NotBlank @Size(max=500) String reason) {}
