package com.example.backend.controller;
import com.example.backend.dto.cart.*;
import com.example.backend.entity.CrmEventType;
import com.example.backend.service.CartService;
import com.example.backend.service.CrmEventTracker;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/cart")
public class CartController {
    private final CartService service;
    private final CrmEventTracker crm;
    public CartController(CartService service, CrmEventTracker crm) { this.service = service; this.crm = crm; }
    @GetMapping public CartResponse get(@AuthenticationPrincipal UUID userId) { return service.get(userId); }
    @PostMapping("/items") public CartResponse add(@AuthenticationPrincipal UUID userId,
            @RequestHeader(value = TrackingController.ANONYMOUS_HEADER, required = false) String anonymousId,
            @Valid @RequestBody CartItemRequest r) {
        CartResponse cart = service.add(userId, r.productId(), r.quantity());
        crm.track(anonymousId, userId, r.productId(), CrmEventType.ADD_TO_CART);   // sau khi thêm giỏ đã commit
        return cart;
    }
    @PatchMapping("/items/{productId}") public CartResponse update(@AuthenticationPrincipal UUID userId, @PathVariable UUID productId, @Valid @RequestBody CartQuantityRequest r) {
        return service.update(userId, productId, r.quantity());
    }
    @DeleteMapping("/items/{productId}") public CartResponse remove(@AuthenticationPrincipal UUID userId, @PathVariable UUID productId) { return service.remove(userId, productId); }
}
