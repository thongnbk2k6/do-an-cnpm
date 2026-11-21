package com.example.backend.controller;
import com.example.backend.dto.cart.CartResponse;
import com.example.backend.dto.order.*;
import com.example.backend.integration.sepay.SepayProperties;
import com.example.backend.service.OrderService;
import jakarta.validation.Valid;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class OrderController {
    private final OrderService service;
    private final SepayProperties sepayProperties;

    public OrderController(OrderService service, SepayProperties sepayProperties) {
        this.service = service;
        this.sepayProperties = sepayProperties;
    }

    @PostMapping("/checkout/previews") public CartResponse preview(@AuthenticationPrincipal UUID userId) { return service.preview(userId); }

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
    @PostMapping("/orders/{id}/cancellations") public OrderResponse cancel(@AuthenticationPrincipal UUID userId, @PathVariable UUID id) { return service.requestCancellation(userId, id); }
    @PostMapping("/admin/orders/{id}/cancellation-decisions") public OrderResponse decide(@PathVariable UUID id, @Valid @RequestBody CancellationDecisionRequest request) { return service.decideCancellation(id, request.approved()); }
}
