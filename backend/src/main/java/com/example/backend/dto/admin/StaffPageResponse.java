package com.example.backend.dto.admin;
import java.util.List;
public record StaffPageResponse(List<StaffResponse> items, int page, int size, long totalItems) {}
