package com.example.backend.dto.admin;
import com.example.backend.dto.UserResponse;
import java.util.List;
public record StaffPageResponse(List<UserResponse> items, int page, int size, long totalItems) {}
