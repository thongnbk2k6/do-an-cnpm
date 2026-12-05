package com.example.backend.dto.admin;

import jakarta.validation.constraints.*;

public record TestEmailRequest(@NotBlank @Email @Size(max = 255) String to) {}
