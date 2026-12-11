package com.example.backend.dto.compatibility;
import jakarta.validation.constraints.NotNull;
public record RuleStatusRequest(@NotNull Boolean active) {}
