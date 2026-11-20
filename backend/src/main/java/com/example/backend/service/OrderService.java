package com.example.backend.service;

import com.example.backend.dto.cart.CartResponse;
import com.example.backend.dto.order.*;
import com.example.backend.entity.*;
import com.example.backend.repository.*;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.time.Clock;
import java.time.Instant;
import java.util.*;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class OrderService {
    private final CartService cartService;
    private final CartItemRepository cartItems;
    private final UserRepository users;
    private final ProductRepository products;
    private final CustomerOrderRepository orders;
    private final OrderItemRepository orderItems;
    private final EntityManager entityManager;
    private final InventoryService inventory;
    private final Clock clock;
    public OrderService(CartService cartService, CartItemRepository cartItems, UserRepository users,
                        ProductRepository products, CustomerOrderRepository orders, OrderItemRepository orderItems,
                        EntityManager entityManager, InventoryService inventory, Clock clock) {
        this.cartService = cartService; this.cartItems = cartItems; this.users = users;
        this.products = products; this.orders = orders; this.orderItems = orderItems; this.entityManager = entityManager;
        this.inventory = inventory;
        this.clock = clock;
    }
    @Transactional
    public CartResponse preview(UUID userId) { return cartService.view(cartService.getOrCreateLocked(userId)); }
    @Transactional
    public OrderResponse place(UUID userId, PlaceOrderRequest request) {
        if (!"COD".equals(request.paymentMethod())) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Only COD is supported");
        Cart cart = cartService.getOrCreateLocked(userId);
        List<CartItem> entries = cartItems.findByCartId(cart.getId()).stream()
                .sorted(Comparator.comparing(i -> i.getProduct().getId())).toList();
        if (entries.isEmpty()) throw CartService.conflict("Cart is empty");
        var lockedProducts = new ArrayList<Product>(entries.size());
        for (CartItem entry : entries) {
            Product product = products.findForUpdate(entry.getProduct().getId())
                    .orElseThrow(() -> CartService.conflict("Product is no longer available"));
            entityManager.refresh(product, LockModeType.PESSIMISTIC_WRITE);
            lockedProducts.add(product);
        }
        Instant now = clock.instant();
        var reserved = inventory.reservedQuantities(lockedProducts.stream().map(Product::getId).toList(), now);
        long total = 0;
        try {
            for (int i = 0; i < entries.size(); i++) {
                Product product = lockedProducts.get(i);
                int quantity = entries.get(i).getQuantity();
                if (!product.isActive() || quantity > inventory.availableQuantity(product, reserved)) {
                    throw CartService.conflict("Product unavailable or stock changed");
                }
                total = Math.addExact(total, Math.multiplyExact(product.getPrice(), (long) quantity));
            }
        } catch (ArithmeticException ex) { throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Order total is too large"); }
        if (total != request.confirmedTotal()) throw CartService.conflict("PRICE_OR_STOCK_CHANGED: review the current cart");
        User user = users.findById(userId).orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        ShippingAddress a = request.shippingAddress();
        CustomerOrder order = orders.save(new CustomerOrder(user, total, a.recipientName(), a.phone(), a.street(),
                a.ward(), a.province(), now));
        var lines = new ArrayList<OrderItem>();
        for (int i = 0; i < entries.size(); i++) {
            Product product = lockedProducts.get(i);
            int quantity = entries.get(i).getQuantity();
            product.setQuantity(product.getQuantity() - quantity);
            lines.add(new OrderItem(order, product, quantity));
        }
        orderItems.saveAll(lines);
        cartItems.deleteAll(entries);
        return toResponse(order, lines);
    }
    @Transactional(readOnly = true)
    public OrderPageResponse list(UUID userId, int page, int size) {
        if (page < 0 || size < 1 || size > 100) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid pagination");
        var result = orders.findByUserId(userId, PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt").and(Sort.by("id"))));
        return new OrderPageResponse(result.getContent().stream().map(o -> toResponse(o, orderItems.findByOrderId(o.getId()))).toList(), page, size, result.getTotalElements());
    }
    @Transactional(readOnly = true)
    public OrderResponse get(UUID userId, UUID id) {
        CustomerOrder order = orders.findByIdAndUserId(id, userId).orElseThrow(OrderService::notFound);
        return toResponse(order, orderItems.findByOrderId(id));
    }
    @Transactional(readOnly = true)
    public OrderPageResponse listAdmin(int page, int size) {
        if (page < 0 || size < 1 || size > 100) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid pagination");
        var result = orders.findAll(PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt").and(Sort.by("id"))));
        return new OrderPageResponse(result.getContent().stream().map(o -> toResponse(o, orderItems.findByOrderId(o.getId()))).toList(), page, size, result.getTotalElements());
    }
    @Transactional(readOnly = true)
    public OrderResponse getAdmin(UUID id) {
        CustomerOrder order = orders.findById(id).orElseThrow(OrderService::notFound);
        return toResponse(order, orderItems.findByOrderId(id));
    }
    @Transactional
    public OrderResponse updateStatus(UUID id, OrderStatus next) {
        CustomerOrder order = orders.findForUpdate(id).orElseThrow(OrderService::notFound);
        boolean allowed = switch (order.getStatus()) {
            case CONFIRMED -> next == OrderStatus.PROCESSING || next == OrderStatus.ON_HOLD;
            case PROCESSING -> next == OrderStatus.ON_HOLD;
            case ON_HOLD -> next == OrderStatus.PROCESSING;
            default -> false;
        };
        if (!allowed) throw CartService.conflict("Invalid order status transition");
        order.transitionTo(next);
        return toResponse(order, orderItems.findByOrderId(id));
    }
    @Transactional
    public OrderResponse requestCancellation(UUID userId, UUID id) {
        CustomerOrder order = orders.findOwnedForUpdate(id, userId).orElseThrow(OrderService::notFound);
        if (!EnumSet.of(OrderStatus.CONFIRMED, OrderStatus.PROCESSING, OrderStatus.ON_HOLD).contains(order.getStatus()))
            throw CartService.conflict("Order cannot be cancelled in its current state");
        order.requestCancellation();
        return toResponse(order, orderItems.findByOrderId(id));
    }
    @Transactional
    public OrderResponse decideCancellation(UUID id, boolean approve) {
        CustomerOrder order = orders.findForUpdate(id).orElseThrow(OrderService::notFound);
        if (order.getStatus() != OrderStatus.CANCEL_REQUESTED) throw CartService.conflict("No pending cancellation request");
        List<OrderItem> lines = orderItems.findByOrderId(id);
        if (approve) {
            for (OrderItem line : lines.stream().sorted(Comparator.comparing(i -> i.getProduct().getId())).toList()) {
                Product product = products.findForUpdate(line.getProduct().getId()).orElseThrow(OrderService::notFound);
                entityManager.refresh(product, LockModeType.PESSIMISTIC_WRITE);
                try { product.setQuantity(Math.addExact(product.getQuantity(), line.getQuantity())); }
                catch (ArithmeticException ex) { throw CartService.conflict("Stock quantity exceeds supported limit"); }
            }
            order.approveCancellation();
        } else order.rejectCancellation();
        return toResponse(order, lines);
    }
    private OrderResponse toResponse(CustomerOrder o, List<OrderItem> lines) {
        ShippingAddress a = new ShippingAddress(o.getRecipientName(), o.getPhone(), o.getStreet(), o.getWard(), o.getProvince());
        return new OrderResponse(o.getId(), o.getStatus(), o.getTotal(), o.getPaymentMethod(), a, o.getCreatedAt(),
                lines.stream().map(i -> new OrderResponse.Item(i.getProduct().getId(), i.getProductName(), i.getUnitPrice(), i.getQuantity())).toList());
    }
    private static ResponseStatusException notFound() { return new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"); }
}
