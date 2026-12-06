package com.example.backend.service;

import com.example.backend.dto.cart.CartResponse;
import com.example.backend.entity.*;
import com.example.backend.repository.*;
import java.time.Clock;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class CartService {
    private final CustomerRepository customers;
    private final CartRepository carts;
    private final CartItemRepository items;
    private final ProductRepository products;
    private final InventoryService inventory;
    private final PricingService pricing;
    private final Clock clock;

    public CartService(CustomerRepository customers, CartRepository carts, CartItemRepository items,
            ProductRepository products, InventoryService inventory, PricingService pricing, Clock clock) {
        this.customers = customers; 
        this.carts = carts; 
        this.items = items; 
        this.products = products;
        this.inventory = inventory;
        this.pricing = pricing;
        this.clock = clock;
    }

    @Transactional
    public CartResponse get(UUID userId) { return view(getOrCreateLocked(userId)); }

    @Transactional
    public CartResponse add(UUID userId, UUID productId, int quantity) {
        if (quantity < 1) throw badQuantity();
        Cart cart = getOrCreateLocked(userId);
        Product product = products.findByIdAndActiveTrue(productId).orElseThrow(CartService::productNotFound);
        CartItem item = items.findByCartIdAndProductId(cart.getId(), productId).orElse(null);
        long newQuantity = (long) quantity + (item == null ? 0 : item.getQuantity());
        if (newQuantity > inventory.availableQuantity(product, clock.instant())) throw conflict("Insufficient stock");
        if (item == null) items.save(new CartItem(cart, product, (int) newQuantity));
        else item.setQuantity((int) newQuantity);
        items.flush();
        return view(cart);
    }

    @Transactional
    public CartResponse update(UUID userId, UUID productId, int quantity) {
        if (quantity < 1) throw badQuantity();
        Cart cart = getOrCreateLocked(userId);
        CartItem item = items.findByCartIdAndProductId(cart.getId(), productId).orElseThrow(CartService::itemNotFound);
        Product product = item.getProduct();
        if (!product.isActive() || quantity > inventory.availableQuantity(product, clock.instant())) {
            throw conflict("Product unavailable or insufficient stock");
        }
        item.setQuantity(quantity);
        items.flush();
        return view(cart);
    }
    
    @Transactional
    public CartResponse remove(UUID userId, UUID productId) {
        Cart cart = getOrCreateLocked(userId);
        CartItem item = items.findByCartIdAndProductId(cart.getId(), productId).orElseThrow(CartService::itemNotFound);
        items.delete(item);
        items.flush();
        return view(cart);
    }
    /** Chỉ Customer có giỏ hàng; tài khoản Staff/Owner không mua hàng được (403). */
    Cart getOrCreateLocked(UUID userId) {
        Customer customer = lockCustomer(customers, userId);
        return carts.findByCustomerId(userId).orElseGet(() -> carts.saveAndFlush(new Cart(customer)));
    }
    static Customer lockCustomer(CustomerRepository customers, UUID userId) {
        return customers.findForUpdate(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "Only customer accounts can shop"));
    }
    CartResponse view(Cart cart) {
        List<CartItem> entries = items.findByCartId(cart.getId()).stream()
                .sorted(Comparator.comparing(i -> i.getProduct().getId())).toList();
        Instant now = clock.instant();
        var reserved = inventory.reservedQuantities(
                entries.stream().map(item -> item.getProduct().getId()).toList(), now);
        // Cùng quy tắc giá với checkout (OrderService), nên tổng tiền khách thấy khớp với lúc đặt hàng.
        var quotes = pricing.quote(entries.stream().map(i -> new PricingService.Line(i.getProduct(), i.getQuantity())).toList(),
                cart.getCustomer().getId(), now);
        try {
            long total = 0;
            var result = new java.util.ArrayList<CartResponse.Item>();
            for (int i = 0; i < entries.size(); i++) {
                CartItem item = entries.get(i);
                Product p = item.getProduct();
                PricingService.LineQuote quote = quotes.get(i);
                long subtotal = Math.multiplyExact(quote.unitPrice(), (long) item.getQuantity());
                total = Math.addExact(total, subtotal);
                int available = inventory.availableQuantity(p, reserved);
                result.add(new CartResponse.Item(p.getId(), p.getName(), quote.unitPrice(), item.getQuantity(), subtotal,
                        p.isActive() && item.getQuantity() <= available, available, p.getPrice(), quote.flashSale()));
            }
            return new CartResponse(List.copyOf(result), total);
        } catch (ArithmeticException ex) { throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Cart total is too large"); }
    }
    private static ResponseStatusException badQuantity() { return new ResponseStatusException(HttpStatus.BAD_REQUEST, "Quantity must be positive"); }
    private static ResponseStatusException itemNotFound() { return new ResponseStatusException(HttpStatus.NOT_FOUND, "Cart item not found"); }
    private static ResponseStatusException productNotFound() { return new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found"); }
    static ResponseStatusException conflict(String message) { return new ResponseStatusException(HttpStatus.CONFLICT, message); }
}
