package com.example.backend.dto.cart;
import jakarta.validation.constraints.*;
public record CartQuantityRequest(@NotNull @Min(1) Integer quantity) {}
