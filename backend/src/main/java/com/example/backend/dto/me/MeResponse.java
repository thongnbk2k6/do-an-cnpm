package com.example.backend.dto.me;

import com.example.backend.entity.Role;
import java.util.UUID;

/** Hồ sơ người đang đăng nhập; phone chỉ có với khách hàng. */
public record MeResponse(UUID id, String fullName, String email, Role role, String phone) {}
