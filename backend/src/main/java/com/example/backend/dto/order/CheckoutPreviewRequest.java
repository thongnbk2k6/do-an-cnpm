package com.example.backend.dto.order;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;
/** Xem lại giá / tồn kho của các sản phẩm được chọn trong giỏ; productIds null = cả giỏ. */
public record CheckoutPreviewRequest(@Size(min = 1, max = 100) List<@NotNull UUID> productIds) {}
