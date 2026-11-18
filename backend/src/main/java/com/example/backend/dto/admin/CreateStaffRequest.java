package com.example.backend.dto.admin;
import jakarta.validation.constraints.*;
public record CreateStaffRequest(@NotBlank @Size(max=255) String fullName, @NotBlank @Email @Size(max=255) String email,
                                 @NotBlank @Size(min=8, max=72) String password) {}
