package com.example.backend.dto.order;
import java.util.List;
public record OrderPageResponse(List<OrderResponse> items, int page, int size, long totalItems) {}
