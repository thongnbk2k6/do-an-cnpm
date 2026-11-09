package com.example.backend.dto.admin;
import com.example.backend.entity.Role;
import jakarta.validation.constraints.NotNull;
public record StaffRoleRequest(@NotNull Role role) {}
