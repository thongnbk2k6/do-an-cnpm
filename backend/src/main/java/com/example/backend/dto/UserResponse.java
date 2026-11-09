package com.example.backend.dto;

import com.example.backend.entity.Role;
import java.util.UUID;

public record UserResponse(
        UUID id,
        String fullName,
        String email,
        Role role
) {
}
