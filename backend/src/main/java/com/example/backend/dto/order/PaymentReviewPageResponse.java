package com.example.backend.dto.order;
import java.util.List;
public record PaymentReviewPageResponse(List<PaymentReviewResponse> items, int page, int size, long totalItems) {}
