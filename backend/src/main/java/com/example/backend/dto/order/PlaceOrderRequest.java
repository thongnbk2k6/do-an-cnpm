package com.example.backend.dto.order;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
public record PlaceOrderRequest(@NotNull @Valid ShippingAddress shippingAddress,
                                @NotBlank @Pattern(regexp = "COD") String paymentMethod,
                                @NotNull @Min(0) Long confirmedTotal) {}
