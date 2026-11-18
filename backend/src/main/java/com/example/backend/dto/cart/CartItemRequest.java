package com.example.backend.dto.cart;
import jakarta.validation.constraints.*;
import java.util.UUID;
public record CartItemRequest(@NotNull UUID productId, @NotNull @Min(1) Integer quantity) {}
