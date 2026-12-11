package com.example.backend.dto.compatibility;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
/** Một thông số kỹ thuật: mã danh mục (CPU, GPU…) và spec_key (socket, tdpW…). */
public record SpecRef(@NotBlank @Size(max = 40) String category, @NotBlank @Size(max = 60) String spec) {}
