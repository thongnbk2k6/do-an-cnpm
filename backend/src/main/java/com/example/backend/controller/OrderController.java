package com.example.backend.controller;
import com.example.backend.dto.cart.CartResponse;
import com.example.backend.dto.order.*;
import com.example.backend.integration.sepay.SepayProperties;
import com.example.backend.service.OrderService;
import com.example.backend.service.SepayAttempts;
import com.example.backend.service.SepayReconciliation;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1")
public class OrderController {
    private final OrderService service;
    private final SepayProperties sepayProperties;
    private final SepayReconciliation sepayReconciliation;

    public OrderController(OrderService service, SepayProperties sepayProperties, SepayReconciliation sepayReconciliation) {
        this.service = service;
        this.sepayProperties = sepayProperties;
        this.sepayReconciliation = sepayReconciliation;
    }

    /** Body tùy chọn { productIds }: chỉ xem lại các sản phẩm được chọn để thanh toán. */
    @PostMapping("/checkout/previews") public CartResponse preview(@AuthenticationPrincipal UUID userId,
            @Valid @RequestBody(required = false) CheckoutPreviewRequest request) {
        return service.preview(userId, request == null ? null : request.productIds());
    }

    @GetMapping("/checkout/payment-options")
    public Map<String, Boolean> paymentOptions() {
        return Map.of("sepay", sepayProperties.enabled());
    }

    @PostMapping("/orders")
    @ResponseStatus(HttpStatus.CREATED)
    public OrderResponse place(@AuthenticationPrincipal UUID userId,
            @Valid @RequestBody PlaceOrderRequest request,
            @RequestHeader(value = "Idempotency-Key", required = false) UUID checkoutKey) {
        return service.place(userId, request, checkoutKey);
    }
    @GetMapping("/orders") public OrderPageResponse list(@AuthenticationPrincipal UUID userId,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) { return service.list(userId, page, size); }
    @GetMapping("/orders/{id}") public OrderResponse get(@AuthenticationPrincipal UUID userId, @PathVariable UUID id) { return service.get(userId, id); }
    @PostMapping("/orders/{id}/payment-attempts")
    public SepayAttempts.AttemptForm retryPayment(@AuthenticationPrincipal UUID userId, @PathVariable UUID id,
            @Valid @RequestBody RetryPaymentRequest request) {
        return sepayReconciliation.retry(userId, id, request.previousPaymentId());
    }

    @PostMapping("/orders/{id}/cancellations")
    public OrderResponse cancel(@AuthenticationPrincipal UUID userId, @PathVariable UUID id) {
        return sepayReconciliation.cancelOrder(userId, id);
    }

    /** Khách xác nhận đã nhận hàng: DELIVERED → COMPLETED. */
    @PostMapping("/orders/{id}/receipt-confirmations")
    public OrderResponse confirmReceipt(@AuthenticationPrincipal UUID userId, @PathVariable UUID id) {
        return service.confirmReceipt(userId, id);
    }

    @PostMapping("/admin/orders/{id}/cancellation-decisions") public OrderResponse decide(@AuthenticationPrincipal UUID staffId, @PathVariable UUID id, @Valid @RequestBody CancellationDecisionRequest request) { 
        return service.decideCancellation(staffId, id, request.approved()); 
    }
    
    public record RetryPaymentRequest(@NotNull UUID previousPaymentId) {}

    @ExceptionHandler(ResponseStatusException.class)
    ProblemDetail orderError(ResponseStatusException ex) {
        return ex.getBody();
    }
}
