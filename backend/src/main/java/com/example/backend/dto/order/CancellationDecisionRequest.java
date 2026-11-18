package com.example.backend.dto.order;
import jakarta.validation.constraints.NotNull;
public record CancellationDecisionRequest(@NotNull Boolean approved) {}
