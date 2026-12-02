package com.example.backend.service;

import com.example.backend.dto.order.DeliverySyncRequest;
import com.example.backend.dto.order.OrderResponse;
import com.example.backend.entity.*;
import com.example.backend.repository.*;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.time.Clock;
import java.time.Instant;
import java.util.Comparator;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * Giai đoạn giao hàng do nhân viên thao tác:
 * PROCESSING → READY_TO_SHIP → SHIPPING → DELIVERED
 *                                  ↕
 *                           DELIVERY_FAILED → RETURNED (COD) | REFUND_PENDING (SePay)
 *
 * Mỗi thao tác: kiểm tra nhân viên → khóa đơn → kiểm tra trạng thái → đổi entity → ghi lịch sử.
 * Khóa đơn đủ để tuần tự hóa thao tác trên shipment vì Order - Shipment là 1 - 1.
 */
@Service
public class ShipmentService {
    private final CustomerOrderRepository orders;
    private final ShipmentRepository shipments;
    private final StaffRepository staff;
    private final PaymentRepository payments;
    private final OrderItemRepository orderItems;
    private final ProductRepository products;
    private final OrderStatusHistoryRepository history;
    private final EntityManager entityManager;
    private final OrderService orderService;
    private final Clock clock;

    public ShipmentService(CustomerOrderRepository orders, ShipmentRepository shipments, StaffRepository staff,
                           PaymentRepository payments, OrderItemRepository orderItems, ProductRepository products,
                           OrderStatusHistoryRepository history, EntityManager entityManager,
                           OrderService orderService, Clock clock) {
        this.orders = orders;
        this.shipments = shipments;
        this.staff = staff;
        this.payments = payments;
        this.orderItems = orderItems;
        this.products = products;
        this.history = history;
        this.entityManager = entityManager;
        this.orderService = orderService;
        this.clock = clock;
    }

    /** Tạo vận đơn: PROCESSING → READY_TO_SHIP. Mỗi đơn chỉ có một vận đơn. */
    @Transactional
    public OrderResponse create(UUID staffId, UUID orderId, String carrier, String trackingNumber) {
        Staff actor = findStaff(staffId);
        CustomerOrder order = lockOrder(orderId);
        requireStatus(order, OrderStatus.PROCESSING);
        if (shipments.findByOrderId(orderId).isPresent()) {
            throw CartService.conflict("Order already has a shipment");
        }
        shipments.save(new Shipment(order, requireText(carrier, "carrier"),
                requireText(trackingNumber, "trackingNumber"), clock.instant()));
        changeStatus(order, actor, OrderStatus.READY_TO_SHIP);
        return orderService.view(order);
    }

    /** Sửa hãng / mã vận đơn nhập nhầm, chỉ trước khi shipper lấy hàng. */
    @Transactional
    public OrderResponse updateTracking(UUID staffId, UUID orderId, String carrier, String trackingNumber) {
        Staff actor = findStaff(staffId);
        CustomerOrder order = lockOrder(orderId);
        requireStatus(order, OrderStatus.READY_TO_SHIP);
        guard(() -> shipmentOf(orderId).updateTracking(requireText(carrier, "carrier"),
                requireText(trackingNumber, "trackingNumber")));
        order.assignStaff(actor);
        return orderService.view(order);
    }

    /**
     * API-71: áp dụng một sự kiện giao hàng (cùng điểm vào cho webhook của hãng vận chuyển sau này).
     * Cần @Transactional ở đây: gọi nội bộ this.pickup(...) không đi qua proxy nên annotation của hàm con không có tác dụng.
     */
    @Transactional
    public OrderResponse sync(UUID staffId, UUID orderId, DeliverySyncRequest.Event event) {
        return switch (event) {
            case PICKED_UP -> pickup(staffId, orderId);
            case DELIVERED -> deliver(staffId, orderId);
            case FAILED -> fail(staffId, orderId);
            case RETRY -> retry(staffId, orderId);
            case RETURNED -> receiveReturn(staffId, orderId);
        };
    }

    /** Shipper lấy hàng: READY_TO_SHIP → SHIPPING. */
    @Transactional
    public OrderResponse pickup(UUID staffId, UUID orderId) {
        Staff actor = findStaff(staffId);
        CustomerOrder order = lockOrder(orderId);
        requireStatus(order, OrderStatus.READY_TO_SHIP);
        Instant now = clock.instant();
        guard(() -> shipmentOf(orderId).markInTransit(now));
        changeStatus(order, actor, OrderStatus.SHIPPING);
        return orderService.view(order);
    }

    /** Giao thành công: SHIPPING → DELIVERED. Đơn COD được ghi nhận đã thu tiền. */
    @Transactional
    public OrderResponse deliver(UUID staffId, UUID orderId) {
        Staff actor = findStaff(staffId);
        CustomerOrder order = lockOrder(orderId);
        requireStatus(order, OrderStatus.SHIPPING);
        Instant now = clock.instant();
        guard(() -> shipmentOf(orderId).markDelivered(now));
        if (isCod(order)) {
            guard(() -> pendingCodPayment(orderId).markCodCollected(now));
        }
        OrderStatus previous = order.getStatus();
        order.markDelivered(now);
        recordHistory(order, actor, previous);
        return orderService.view(order);
    }

    /** Giao thất bại: SHIPPING → DELIVERY_FAILED. */
    @Transactional
    public OrderResponse fail(UUID staffId, UUID orderId) {
        Staff actor = findStaff(staffId);
        CustomerOrder order = lockOrder(orderId);
        requireStatus(order, OrderStatus.SHIPPING);
        guard(() -> shipmentOf(orderId).markFailed());
        changeStatus(order, actor, OrderStatus.DELIVERY_FAILED);
        return orderService.view(order);
    }

    /** Giao lại: DELIVERY_FAILED → SHIPPING. */
    @Transactional
    public OrderResponse retry(UUID staffId, UUID orderId) {
        Staff actor = findStaff(staffId);
        CustomerOrder order = lockOrder(orderId);
        requireStatus(order, OrderStatus.DELIVERY_FAILED);
        Instant now = clock.instant();
        guard(() -> shipmentOf(orderId).markInTransit(now));
        changeStatus(order, actor, OrderStatus.SHIPPING);
        return orderService.view(order);
    }

    /**
     * Hàng hoàn đã về kho: DELIVERY_FAILED → RETURNED (COD) hoặc REFUND_PENDING (SePay đã thanh toán).
     * Cả COD và SePay đều đã trừ tồn kho trước khi giao, nên luôn cộng lại kho.
     */
    @Transactional
    public OrderResponse receiveReturn(UUID staffId, UUID orderId) {
        Staff actor = findStaff(staffId);
        CustomerOrder order = lockOrder(orderId);
        requireStatus(order, OrderStatus.DELIVERY_FAILED);
        Instant now = clock.instant();
        guard(() -> shipmentOf(orderId).markReturned(now));

        // Khóa sản phẩm theo thứ tự id cố định để tránh deadlock với giao dịch khác.
        var lines = orderItems.findByOrderId(orderId).stream()
                .sorted(Comparator.comparing(line -> line.getProduct().getId())).toList();
        for (OrderItem line : lines) {
            Product product = products.findForUpdate(line.getProduct().getId())
                    .orElseThrow(() -> CartService.conflict("Product no longer exists"));
            entityManager.refresh(product, LockModeType.PESSIMISTIC_WRITE);
            try {
                product.setQuantity(Math.addExact(product.getQuantity(), line.getQuantity()));
            } catch (ArithmeticException ex) {
                throw CartService.conflict("Stock quantity exceeds supported limit");
            }
        }

        if (isCod(order)) {
            guard(() -> pendingCodPayment(orderId).cancelCod(now));
            changeStatus(order, actor, OrderStatus.RETURNED);
        } else {
            Payment charge = payments.findByOrder_IdAndTypeAndAppliedToOrderTrue(orderId, PaymentType.PAYMENT)
                    .orElseThrow(() -> CartService.conflict("No captured payment to refund"));
            payments.save(Payment.pendingRefund(charge, now));
            changeStatus(order, actor, OrderStatus.REFUND_PENDING);
        }
        return orderService.view(order);
    }

    private Staff findStaff(UUID staffId) {
        return staff.findById(staffId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "Staff account required"));
    }

    private CustomerOrder lockOrder(UUID orderId) {
        return orders.findForUpdate(orderId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"));
    }

    private Shipment shipmentOf(UUID orderId) {
        return shipments.findByOrderId(orderId)
                .orElseThrow(() -> CartService.conflict("Order has no shipment"));
    }

    private Payment pendingCodPayment(UUID orderId) {
        return payments.findByOrder_IdAndTypeAndStatus(orderId, PaymentType.PAYMENT, PaymentStatus.PENDING)
                .orElseThrow(() -> CartService.conflict("No pending COD payment for this order"));
    }

    private static boolean isCod(CustomerOrder order) {
        return "COD".equals(order.getPaymentMethod());
    }

    private static void requireStatus(CustomerOrder order, OrderStatus expected) {
        if (order.getStatus() != expected) {
            throw CartService.conflict("Invalid order status transition from " + order.getStatus());
        }
    }

    private static String requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, field + " is required");
        }
        return value.trim();
    }

    /** Lỗi chuyển trạng thái của entity (IllegalStateException) được trả về client dưới dạng 409. */
    private static void guard(Runnable action) {
        try {
            action.run();
        } catch (IllegalStateException ex) {
            throw CartService.conflict(ex.getMessage());
        }
    }

    private void changeStatus(CustomerOrder order, Staff actor, OrderStatus next) {
        OrderStatus previous = order.getStatus();
        order.transitionTo(next);
        recordHistory(order, actor, previous);
    }

    private void recordHistory(CustomerOrder order, Staff actor, OrderStatus previous) {
        history.save(new OrderStatusHistory(order, actor.getUser(), previous, order.getStatus()));
        order.assignStaff(actor);
    }
}
