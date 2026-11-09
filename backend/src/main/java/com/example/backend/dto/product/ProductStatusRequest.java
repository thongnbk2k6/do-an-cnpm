package com.example.backend.dto.product;
import jakarta.validation.constraints.NotNull;
public record ProductStatusRequest(@NotNull Boolean active) {}
