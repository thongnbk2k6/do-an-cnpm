package com.example.backend.service;

import com.example.backend.dto.cart.CartResponse;
import com.example.backend.dto.order.*;
import com.example.backend.entity.*;
import com.example.backend.integration.sepay.SepayCheckoutSigner;
import com.example.backend.integration.sepay.SepayProperties;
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
    private final PaymentRepository payments;
    private final EntityManager entityManager;
    private final InventoryService inventory;
    private final Clock clock;
    private final SepayProperties sepayProperties;
    private final SepayCheckoutSigner signer;

    public OrderService(CartService cartService, CartItemRepository cartItems, UserRepository users,
                        ProductRepository products, CustomerOrderRepository orders, OrderItemRepository orderItems,
                        EntityManager entityManager, InventoryService inventory, Clock clock,
                        PaymentRepository payments, SepayProperties sepayProperties, SepayCheckoutSigner signer) {
        this.cartService = cartService; this.cartItems = cartItems; this.users = users;
        this.products = products; this.orders = orders; this.orderItems = orderItems; this.entityManager = entityManager;
        this.payments = payments;
        this.inventory = inventory;
        this.clock = clock;
        this.sepayProperties = sepayProperties;
        this.signer = signer;
    }
    @Transactional
    public CartResponse preview(UUID userId) { return cartService.view(cartService.getOrCreateLocked(userId)); }
    @Transactional
    public OrderResponse place(UUID userId, PlaceOrderRequest request, UUID checkoutKey) {
        boolean sepay = "SEPAY".equals(request.paymentMethod());
        if (!sepay && !"COD".equals(request.paymentMethod())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported payment method");
        }
        if (sepay && checkoutKey == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Idempotency-Key is required for SePay");
        }

        Cart cart = cartService.getOrCreateLocked(userId);
        // The cart's user lock serializes replay lookup and order creation for this customer.
        if (sepay) {
            Optional<CustomerOrder> existing = orders.findByUserIdAndCheckoutKey(userId, checkoutKey);
            if (existing.isPresent()) {
                CustomerOrder order = existing.get();
                if (!request.paymentMethod().equals(order.getPaymentMethod()) || order.getTotal() != request.confirmedTotal()
                        || !shippingOf(order).equals(request.shippingAddress())) {
                    throw CartService.conflict("Idempotency-Key was already used with different checkout data");
                }
                return detailResponse(order, orderItems.findByOrderId(order.getId()));
            }
            if (!sepayProperties.enabled()) {
                throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "SePay checkout is unavailable");
            }
        }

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
        if (sepay && total <= 0) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "SePay requires a positive amount");
        }

        User user = users.findById(userId).orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        ShippingAddress a = request.shippingAddress();
        CustomerOrder order = orders.save(sepay
                ? CustomerOrder.pendingSepay(user, total, a.recipientName(), a.phone(), a.street(), a.ward(),
                        a.province(), now, now.plus(sepayProperties.reservationTtl()), checkoutKey)
                : new CustomerOrder(user, total, a.recipientName(), a.phone(), a.street(),
                        a.ward(), a.province(), now));
        var lines = new ArrayList<OrderItem>(entries.size());
        for (int i = 0; i < entries.size(); i++) {
            Product product = lockedProducts.get(i);
            int quantity = entries.get(i).getQuantity();
            if (!sepay) {
                product.setQuantity(product.getQuantity() - quantity);
            }
            lines.add(new OrderItem(order, product, quantity));
        }
        orderItems.saveAll(lines);
        cartItems.deleteAll(entries);
        if (!sepay) {
            return toResponse(order, lines);
        }

        Payment payment = payments.save(Payment.pendingSepay(order, now));
        return toResponse(order, lines, payment, signer.sign(order, payment));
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
        return detailResponse(order, orderItems.findByOrderId(id));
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
        return detailResponse(order, orderItems.findByOrderId(id));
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
        if ("SEPAY".equals(order.getPaymentMethod())) {
            throw CartService.conflict("Cần kiểm tra trạng thái thanh toán trước khi hủy đơn SePay.");
        }
        if (!EnumSet.of(OrderStatus.CONFIRMED, OrderStatus.PROCESSING, OrderStatus.ON_HOLD).contains(order.getStatus()))
            throw CartService.conflict("Order cannot be cancelled in its current state");
        order.requestCancellation();
        return toResponse(order, orderItems.findByOrderId(id));
    }
    @Transactional
    public OrderResponse decideCancellation(UUID id, boolean approve) {
        CustomerOrder order = orders.findForUpdate(id).orElseThrow(OrderService::notFound);
        if (order.getStatus() != OrderStatus.CANCEL_REQUESTED) throw CartService.conflict("No pending cancellation request");
        if (approve && "SEPAY".equals(order.getPaymentMethod())) {
            throw CartService.conflict("Đơn SePay đã thanh toán cần được cửa hàng xử lý thủ công.");
        }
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
    private OrderResponse detailResponse(CustomerOrder order, List<OrderItem> lines) {
        Payment payment = "SEPAY".equals(order.getPaymentMethod())
                ? payments.findByOrder_IdAndTypeAndStatus(order.getId(), PaymentType.PAYMENT, PaymentStatus.PENDING)
                        .or(() -> payments.findByOrder_IdAndTypeAndAppliedToOrderTrue(order.getId(), PaymentType.PAYMENT))
                        .or(() -> payments.findFirstByOrder_IdAndTypeOrderByCreatedAtDescIdDesc(order.getId(), PaymentType.PAYMENT))
                        .orElse(null)
                : null;
        return toResponse(order, lines, payment, null);
    }

    private static ShippingAddress shippingOf(CustomerOrder order) {
        return new ShippingAddress(order.getRecipientName(), order.getPhone(), order.getStreet(),
                order.getWard(), order.getProvince());
    }

    private OrderResponse toResponse(CustomerOrder order, List<OrderItem> lines) {
        return toResponse(order, lines, null, null);
    }

    private OrderResponse toResponse(CustomerOrder order, List<OrderItem> lines, Payment payment,
                                     SepayCheckoutSigner.Form checkout) {
        var items = lines.stream().map(line -> new OrderResponse.Item(
                line.getProduct().getId(), line.getProductName(), line.getUnitPrice(), line.getQuantity())).toList();
        OrderResponse.PaymentView paymentView = payment == null ? null : new OrderResponse.PaymentView(
                payment.getId(), payment.getStatus(), payment.getAmount(), payment.isAppliedToOrder());
        return new OrderResponse(order.getId(), order.getStatus(), order.getTotal(), order.getPaymentMethod(),
                shippingOf(order), order.getCreatedAt(), items, order.getReservedUntil(), paymentView, checkout);
    }
    private static ResponseStatusException notFound() { return new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"); }
}
