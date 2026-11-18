package com.example.backend.dto.order;
import jakarta.validation.constraints.*;
public record ShippingAddress(@NotBlank @Size(max=120) String recipientName, @NotBlank @Size(max=30) String phone,
                              @NotBlank @Size(max=255) String street, @NotBlank @Size(max=120) String ward,
                              @NotBlank @Size(max=120) String province) {}
