package com.example.backend.dto.product;
import jakarta.validation.constraints.*;
import java.util.Map;
import java.util.UUID;
public record CreateProductRequest(
        @NotBlank @Size(max = 80) String sku, @NotBlank @Size(max = 255) String name,
        @NotBlank @Size(max = 120) String brand, String description,
        @NotNull @Min(0) Long price, @NotNull @Min(0) Integer quantity,
        @Size(max = 2048) String imageUrl, @NotNull UUID categoryId,
        Map<String, Object> specifications) {}
