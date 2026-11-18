package com.example.backend.dto.product;
import java.util.List;
public record ProductPageResponse(List<ProductResponse> items, int page, int size, long totalItems) {}
