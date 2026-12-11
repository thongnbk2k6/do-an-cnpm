package com.example.backend.dto.me;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Trường null = giữ nguyên; phone rỗng = xóa số điện thoại. */
public record UpdateProfileRequest(@Size(min = 1, max = 255) String fullName,
                                   @Pattern(regexp = "^$|^[0-9+ .]{8,20}$", message = "Số điện thoại không hợp lệ") String phone) {}
