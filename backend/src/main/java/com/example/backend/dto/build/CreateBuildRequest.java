package com.example.backend.dto.build;

import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record CreateBuildRequest(
        @Size(max = 120) String name,
        @PositiveOrZero Long targetBudget
) {}
