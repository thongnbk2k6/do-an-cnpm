// REST controller handling shopping cart operations and PC build imports
package vn.edu.hcmut.smartpc.modules.commerce.adapter.inbound.web;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import vn.edu.hcmut.smartpc.modules.commerce.application.CartService;
import vn.edu.hcmut.smartpc.modules.commerce.application.CartService.CartView;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
public class CartController {
    private final CartService cartService;

    public CartController(CartService cartService) { this.cartService = cartService; }

    public record UpdateCartItemRequest(Integer quantity) {}
    public record AddBuildToCartRequest(UUID buildId) {}

    @GetMapping("/cart")
    public ResponseEntity<CartView> getCart(@RequestHeader("X-Customer-Id") UUID customerId) {
        return ResponseEntity.ok(cartService.getCart(customerId));
    }

    @PatchMapping("/cart/items/{itemId}")
    public ResponseEntity<CartView> updateItemQuantity(@RequestHeader("X-Customer-Id") UUID customerId, @PathVariable UUID itemId, @RequestBody UpdateCartItemRequest request) {
        int quantity = request != null && request.quantity() != null ? request.quantity() : 1;
        return ResponseEntity.ok(cartService.updateItemQuantity(customerId, itemId, quantity));
    }

    @DeleteMapping("/cart/items/{itemId}")
    public ResponseEntity<CartView> removeItem(@RequestHeader("X-Customer-Id") UUID customerId, @PathVariable UUID itemId) {
        return ResponseEntity.ok(cartService.removeItem(customerId, itemId));
    }

    @PostMapping("/cart/builds")
    public ResponseEntity<CartView> addBuildToCart(@RequestHeader("X-Customer-Id") UUID customerId, @RequestBody AddBuildToCartRequest request) {
        if (request == null || request.buildId() == null) throw new IllegalArgumentException("Build ID is required");
        return ResponseEntity.ok(cartService.addBuildToCart(customerId, request.buildId()));
    }
}