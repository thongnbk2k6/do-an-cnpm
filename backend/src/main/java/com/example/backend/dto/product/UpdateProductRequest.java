package com.example.backend.dto.product;
import jakarta.validation.constraints.*;
import java.util.Map;
import java.util.UUID;
public record UpdateProductRequest(
        @Size(min = 1, max = 255) @Pattern(regexp = ".*\\S.*") String name,
        @Size(min = 1, max = 120) @Pattern(regexp = ".*\\S.*") String brand,
        String description, @Min(0) Long price, @Min(0) Integer quantity,
        @Size(max = 2048) String imageUrl, UUID categoryId, Map<String, Object> specifications) {}
