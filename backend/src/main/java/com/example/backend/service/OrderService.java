package com.example.backend.service;

import com.example.backend.dto.cart.CartResponse;
import com.example.backend.dto.order.*;
import com.example.backend.entity.*;
import com.example.backend.repository.*;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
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
    private final CustomerRepository customers;
    private final StaffRepository staff;
    private final ProductRepository products;
    private final CustomerOrderRepository orders;
    private final OrderItemRepository orderItems;
    private final PaymentRepository payments;
    private final OrderStatusHistoryRepository history;
    private final EntityManager entityManager;
    public OrderService(CartService cartService, CartItemRepository cartItems, CustomerRepository customers, StaffRepository staff,
                        ProductRepository products, CustomerOrderRepository orders, OrderItemRepository orderItems,
                        PaymentRepository payments, OrderStatusHistoryRepository history, EntityManager entityManager) {
        this.cartService = cartService; this.cartItems = cartItems; this.customers = customers; this.staff = staff;
        this.products = products; this.orders = orders; this.orderItems = orderItems;
        this.payments = payments; this.history = history; this.entityManager = entityManager;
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
        var lockedProducts = new ArrayList<Product>();
        long total = 0;
        try {
            for (CartItem entry : entries) {
                Product p = products.findForUpdate(entry.getProduct().getId())
                        .orElseThrow(() -> CartService.conflict("Product is no longer available"));
                entityManager.refresh(p, LockModeType.PESSIMISTIC_WRITE);
                if (!p.isActive() || p.getQuantity() < entry.getQuantity()) throw CartService.conflict("Product unavailable or stock changed");
                total = Math.addExact(total, Math.multiplyExact(p.getPrice(), (long) entry.getQuantity()));
                lockedProducts.add(p);
            }
        } catch (ArithmeticException ex) { throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Order total is too large"); }
        if (total != request.confirmedTotal()) throw CartService.conflict("PRICE_OR_STOCK_CHANGED: review the current cart");
        Customer customer = cart.getCustomer();
        ShippingAddress a = request.shippingAddress();
        CustomerOrder order = orders.save(new CustomerOrder(customer, total, a.recipientName(), a.phone(), a.street(), a.ward(), a.province()));
        var lines = new ArrayList<OrderItem>();
        for (int i = 0; i < entries.size(); i++) {
            Product product = lockedProducts.get(i);
            int quantity = entries.get(i).getQuantity();
            product.setQuantity(product.getQuantity() - quantity);
            lines.add(new OrderItem(order, i + 1, product, quantity));
        }
        orderItems.saveAll(lines);
        Payment payment = payments.save(Payment.cashOnDelivery(order));
        history.save(new OrderStatusHistory(order, customer.getUser(), null, order.getStatus()));
        cartItems.deleteAll(entries);
        return toResponse(order, lines, payment.getMethod());
    }
    @Transactional(readOnly = true)
    public OrderPageResponse list(UUID userId, int page, int size) {
        if (page < 0 || size < 1 || size > 100) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid pagination");
        var result = orders.findByCustomerId(userId, PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt").and(Sort.by("id"))));
        return new OrderPageResponse(result.getContent().stream().map(this::toResponse).toList(), page, size, result.getTotalElements());
    }
    @Transactional(readOnly = true)
    public OrderResponse get(UUID userId, UUID id) {
        return toResponse(orders.findByIdAndCustomerId(id, userId).orElseThrow(OrderService::notFound));
    }
    @Transactional(readOnly = true)
    public OrderPageResponse listAdmin(int page, int size) {
        if (page < 0 || size < 1 || size > 100) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid pagination");
        var result = orders.findAll(PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt").and(Sort.by("id"))));
        return new OrderPageResponse(result.getContent().stream().map(this::toResponse).toList(), page, size, result.getTotalElements());
    }
    @Transactional(readOnly = true)
    public OrderResponse getAdmin(UUID id) {
        return toResponse(orders.findById(id).orElseThrow(OrderService::notFound));
    }
    /** Nhân viên chuyển trạng thái; ghi nhận nhân viên xử lý (Processes) và lịch sử trạng thái. */
    @Transactional
    public OrderResponse updateStatus(UUID staffId, UUID id, OrderStatus next) {
        Staff actor = findStaff(staffId);
        CustomerOrder order = orders.findForUpdate(id).orElseThrow(OrderService::notFound);
        boolean allowed = switch (order.getStatus()) {
            case CONFIRMED -> next == OrderStatus.PROCESSING || next == OrderStatus.ON_HOLD;
            case PROCESSING -> next == OrderStatus.ON_HOLD;
            case ON_HOLD -> next == OrderStatus.PROCESSING;
            default -> false;
        };
        if (!allowed) throw CartService.conflict("Invalid order status transition");
        changeStatus(order, actor.getUser(), next);
        order.assignStaff(actor);
        return toResponse(order);
    }
    @Transactional
    public OrderResponse requestCancellation(UUID userId, UUID id) {
        Customer customer = CartService.lockCustomer(customers, userId);
        CustomerOrder order = orders.findOwnedForUpdate(id, userId).orElseThrow(OrderService::notFound);
        if (!EnumSet.of(OrderStatus.CONFIRMED, OrderStatus.PROCESSING, OrderStatus.ON_HOLD).contains(order.getStatus()))
            throw CartService.conflict("Order cannot be cancelled in its current state");
        changeStatus(order, customer.getUser(), OrderStatus.CANCEL_REQUESTED);
        return toResponse(order);
    }
    @Transactional
    public OrderResponse decideCancellation(UUID staffId, UUID id, boolean approve) {
        Staff actor = findStaff(staffId);
        CustomerOrder order = orders.findForUpdate(id).orElseThrow(OrderService::notFound);
        if (order.getStatus() != OrderStatus.CANCEL_REQUESTED) throw CartService.conflict("No pending cancellation request");
        List<OrderItem> lines = orderItems.findByOrderIdOrderByLineNoAsc(id);
        if (approve) {
            for (OrderItem line : lines.stream().sorted(Comparator.comparing(i -> i.getProduct().getId())).toList()) {
                Product product = products.findForUpdate(line.getProduct().getId()).orElseThrow(OrderService::notFound);
                entityManager.refresh(product, LockModeType.PESSIMISTIC_WRITE);
                try { product.setQuantity(Math.addExact(product.getQuantity(), line.getQuantity())); }
                catch (ArithmeticException ex) { throw CartService.conflict("Stock quantity exceeds supported limit"); }
            }
            changeStatus(order, actor.getUser(), OrderStatus.CANCELLED);
        } else {
            // Trạng thái trước yêu cầu hủy được lấy từ lịch sử thay vì lưu trên đơn.
            OrderStatus previous = history.findFirstByOrderIdAndNewStatusOrderByCreatedAtDesc(id, OrderStatus.CANCEL_REQUESTED)
                    .map(OrderStatusHistory::getPreviousStatus)
                    .orElseThrow(() -> CartService.conflict("Cannot determine status before cancellation request"));
            changeStatus(order, actor.getUser(), previous);
        }
        order.assignStaff(actor);
        return toResponse(order, lines, paymentMethod(order));
    }
    private void changeStatus(CustomerOrder order, User actor, OrderStatus next) {
        OrderStatus previous = order.getStatus();
        order.transitionTo(next);
        history.save(new OrderStatusHistory(order, actor, previous, next));
    }
    private Staff findStaff(UUID staffId) {
        return staff.findById(staffId).orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "Staff account required"));
    }
    private String paymentMethod(CustomerOrder order) {
        return payments.findFirstByOrderIdAndType(order.getId(), Payment.Type.PAYMENT).map(Payment::getMethod).orElse(null);
    }
    private OrderResponse toResponse(CustomerOrder o) {
        return toResponse(o, orderItems.findByOrderIdOrderByLineNoAsc(o.getId()), paymentMethod(o));
    }
    private OrderResponse toResponse(CustomerOrder o, List<OrderItem> lines, String paymentMethod) {
        ShippingAddress a = new ShippingAddress(o.getRecipientName(), o.getPhone(), o.getStreet(), o.getWard(), o.getProvince());
        return new OrderResponse(o.getId(), o.getStatus(), o.getTotal(), paymentMethod, a, o.getCreatedAt(),
                lines.stream().map(i -> new OrderResponse.Item(i.getProduct().getId(), i.getProductName(), i.getUnitPrice(), i.getQuantity())).toList());
    }
    private static ResponseStatusException notFound() { return new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"); }
}
