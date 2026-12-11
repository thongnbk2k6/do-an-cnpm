package com.example.backend.dto.admin;

import com.example.backend.entity.Role;
import java.util.List;
import java.util.UUID;

/** Nhân viên trong trang Người dùng & Vai trò; permissions sắp xếp theo tên để giao diện hiển thị ổn định. */
public record StaffResponse(UUID id, String fullName, String email, Role role, List<String> permissions) {}
