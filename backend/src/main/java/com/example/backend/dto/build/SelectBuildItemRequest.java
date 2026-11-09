package com.example.backend.dto.build;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.util.UUID;

public record SelectBuildItemRequest(
        @NotNull UUID productId,
        @NotNull @Positive Integer quantity
) {}
