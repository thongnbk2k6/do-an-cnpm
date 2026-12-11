package com.example.backend.dto.me;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Tạo địa chỉ cần đủ recipientName, phone, street, ward, province (kiểm tra ở service).
 * Sửa địa chỉ: trường null = giữ nguyên, nên {"isDefault": true} chỉ đổi địa chỉ mặc định.
 */
public record AddressRequest(@Size(max = 60) String label,
                             @Size(max = 120) String recipientName,
                             @Pattern(regexp = "^[0-9+ .]{8,20}$", message = "Số điện thoại không hợp lệ") String phone,
                             @Size(max = 255) String street,
                             @Size(max = 120) String ward,
                             @Size(max = 120) String province,
                             Boolean isDefault) {}
