package com.example.backend.dto.order;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;
import java.util.UUID;
/**
 * productIds: các sản phẩm trong giỏ được chọn để thanh toán. Bỏ trống (null) = thanh toán cả giỏ.
 * Sau khi đặt, chỉ các dòng đã mua bị xóa khỏi giỏ.
 */
public record PlaceOrderRequest(@NotNull @Valid ShippingAddress shippingAddress,
                                @NotBlank @Pattern(regexp = "COD|SEPAY") String paymentMethod,
                                @NotNull @Min(0) Long confirmedTotal,
                                @Size(min = 1, max = 100) List<@NotNull UUID> productIds) {
    public PlaceOrderRequest(ShippingAddress shippingAddress, String paymentMethod, Long confirmedTotal) {
        this(shippingAddress, paymentMethod, confirmedTotal, null);
    }
}
