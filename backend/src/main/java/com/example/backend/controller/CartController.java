package com.example.backend.controller;
import com.example.backend.dto.cart.*;
import com.example.backend.service.CartService;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/cart")
public class CartController {
    private final CartService service;
    public CartController(CartService service) { this.service = service; }
    @GetMapping public CartResponse get(@AuthenticationPrincipal UUID userId) { return service.get(userId); }
    @PostMapping("/items") public CartResponse add(@AuthenticationPrincipal UUID userId, @Valid @RequestBody CartItemRequest r) {
        return service.add(userId, r.productId(), r.quantity());
    }
    @PatchMapping("/items/{productId}") public CartResponse update(@AuthenticationPrincipal UUID userId, @PathVariable UUID productId, @Valid @RequestBody CartQuantityRequest r) {
        return service.update(userId, productId, r.quantity());
    }
    @DeleteMapping("/items/{productId}") public CartResponse remove(@AuthenticationPrincipal UUID userId, @PathVariable UUID productId) { return service.remove(userId, productId); }
}
