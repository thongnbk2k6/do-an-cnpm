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
import java.util.stream.Collectors;
import org.springframework.dao.DataIntegrityViolationException;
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
    private final InventoryService inventory;
    private final Clock clock;
    private final SepayProperties sepayProperties;
    private final SepayCheckoutSigner signer;
    private final ShipmentRepository shipments;
    private final PricingService pricing;
    private final FlashSaleGate flashSaleGate;
    private final AuditLogRepository audit;

    public OrderService(CartService cartService, CartItemRepository cartItems, CustomerRepository customers,
                        StaffRepository staff, PaymentRepository payments, OrderStatusHistoryRepository history,
                        ProductRepository products, CustomerOrderRepository orders, OrderItemRepository orderItems,
                        EntityManager entityManager, InventoryService inventory, Clock clock,
                        SepayProperties sepayProperties, SepayCheckoutSigner signer, ShipmentRepository shipments,
                        PricingService pricing, FlashSaleGate flashSaleGate, AuditLogRepository audit) {
        this.audit = audit;
        this.shipments = shipments;
        this.pricing = pricing;
        this.flashSaleGate = flashSaleGate;
        this.cartService = cartService;
        this.cartItems = cartItems;
        this.customers = customers;
        this.staff = staff;
        this.products = products;
        this.orders = orders;
        this.orderItems = orderItems;
        this.payments = payments;
        this.history = history;
        this.entityManager = entityManager;
        this.inventory = inventory;
        this.clock = clock;
        this.sepayProperties = sepayProperties;
        this.signer = signer;
    }

    @Transactional
    public CartResponse preview(UUID userId) { return preview(userId, null); }

    @Transactional
    public CartResponse preview(UUID userId, List<UUID> productIds) {
        return cartService.view(cartService.getOrCreateLocked(userId), productIds);
    }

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
        // The customer lock serializes replay lookup and order creation.
        if (sepay) {
            Optional<CustomerOrder> existing = orders.findByCustomerIdAndCheckoutKey(userId, checkoutKey);
            if (existing.isPresent()) {
                CustomerOrder order = existing.get();
                List<OrderItem> existingLines = orderItems.findByOrderIdOrderByLineNoAsc(order.getId());
                boolean sameSelection = request.productIds() == null || new HashSet<>(request.productIds()).equals(
                        existingLines.stream().map(l -> l.getProduct().getId()).collect(Collectors.toSet()));
                if (!request.paymentMethod().equals(order.getPaymentMethod()) || order.getTotal() != request.confirmedTotal()
                        || !shippingOf(order).equals(request.shippingAddress()) || !sameSelection) {
                    throw CartService.conflict("Idempotency-Key was already used with different checkout data");
                }
                return detailResponse(order, existingLines);
            }
            if (!sepayProperties.enabled()) {
                throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "SePay checkout is unavailable");
            }
        }

        // Chỉ các dòng được chọn (productIds null = cả giỏ); dòng không chọn vẫn ở lại giỏ sau khi đặt.
        List<CartItem> entries = CartService.select(cartItems.findByCartId(cart.getId()), request.productIds()).stream()
                .sorted(Comparator.comparing(i -> i.getProduct().getId())).toList();
        if (entries.isEmpty()) throw CartService.conflict("Cart is empty");
        flashSaleGate.tryReserve(userId, entries.stream()
                .map(entry -> new PricingService.Line(entry.getProduct(), entry.getQuantity())).toList(), clock.instant());
        var lockedProducts = new ArrayList<Product>(entries.size());
        for (CartItem entry : entries) {
            Product product = products.findForUpdate(entry.getProduct().getId())
                    .orElseThrow(() -> CartService.conflict("Product is no longer available"));
            entityManager.refresh(product, LockModeType.PESSIMISTIC_WRITE);
            lockedProducts.add(product);
        }
        Instant now = clock.instant();
        var reserved = inventory.reservedQuantities(lockedProducts.stream().map(Product::getId).toList(), now);
        // Flash sale: báo giá sau khi đã khóa khách hàng (giỏ) và các dòng sản phẩm. Mọi đơn dùng một suất sale
        // đều chứa sản phẩm đó, nên khóa sản phẩm tuần tự hóa việc đếm suất: không bán vượt quota, không vượt giới hạn mỗi khách.
        var quotes = pricing.quote(java.util.stream.IntStream.range(0, entries.size())
                .mapToObj(i -> new PricingService.Line(lockedProducts.get(i), entries.get(i).getQuantity())).toList(), userId, now);
        long total = 0;
        try {
            for (int i = 0; i < entries.size(); i++) {
                Product product = lockedProducts.get(i);
                int quantity = entries.get(i).getQuantity();
                if (!product.isActive() || quantity > inventory.availableQuantity(product, reserved)) {
                    throw CartService.conflict("Product unavailable or stock changed");
                }
                total = Math.addExact(total, Math.multiplyExact(quotes.get(i).unitPrice(), (long) quantity));
            }
        } catch (ArithmeticException ex) { throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Order total is too large"); }
        if (total != request.confirmedTotal()) throw CartService.conflict("PRICE_OR_STOCK_CHANGED: review the current cart");
        if (sepay && total <= 0) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "SePay requires a positive amount");
        }
        Customer customer = cart.getCustomer();
        ShippingAddress a = request.shippingAddress();
        CustomerOrder order = orders.save(sepay
                ? CustomerOrder.pendingSepay(customer, total, a.recipientName(), a.phone(), a.street(), a.ward(),
                        a.province(), now, now.plus(sepayProperties.reservationTtl()), checkoutKey)
                : new CustomerOrder(customer, total, a.recipientName(), a.phone(), a.street(),
                        a.ward(), a.province(), now));
        var lines = new ArrayList<OrderItem>(entries.size());
        for (int i = 0; i < entries.size(); i++) {
            Product product = lockedProducts.get(i);
            int quantity = entries.get(i).getQuantity();
            if (!sepay) {
                product.setQuantity(product.getQuantity() - quantity);
            }
            var quote = quotes.get(i);
            lines.add(new OrderItem(order, i + 1, product, quantity, quote.unitPrice(), quote.item()));
        }
        orderItems.saveAll(lines);
        Payment payment = payments.save(sepay
                ? Payment.pendingSepay(order, now)
                : Payment.cashOnDelivery(order, now));
        history.save(new OrderStatusHistory(order, customer.getUser(), null, order.getStatus()));
        cartItems.deleteAll(entries);

        if (!sepay) {
            return toResponse(order, lines);
        }
        return toResponse(order, lines, payment, signer.sign(order, payment));
    }

    @Transactional(readOnly = true)
    public OrderPageResponse list(UUID userId, int page, int size) {
        if (page < 0 || size < 1 || size > 100) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid pagination");
        var result = orders.findByCustomerId(userId, PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt").and(Sort.by("id"))));
        return new OrderPageResponse(result.getContent().stream().map(this::toResponse).toList(), page, size, result.getTotalElements());
    }

    @Transactional(readOnly = true)
    public OrderResponse get(UUID userId, UUID id) {
        CustomerOrder order = orders.findByIdAndCustomerId(id, userId).orElseThrow(OrderService::notFound);
        return detailResponse(order, orderItems.findByOrderIdOrderByLineNoAsc(id));
    }

    @Transactional(readOnly = true)
    public OrderPageResponse listAdmin(int page, int size) {
        if (page < 0 || size < 1 || size > 100) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid pagination");
        var result = orders.findAll(PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt").and(Sort.by("id"))));
        return new OrderPageResponse(result.getContent().stream().map(this::toResponse).toList(), page, size, result.getTotalElements());
    }

    @Transactional(readOnly = true)
    public OrderResponse getAdmin(UUID id) {
        CustomerOrder order = orders.findById(id).orElseThrow(OrderService::notFound);
        return detailResponse(order, orderItems.findByOrderIdOrderByLineNoAsc(id));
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
        OrderStatus previous = order.getStatus();
        changeStatus(order, actor.getUser(), next);
        audit.save(new AuditLog(actor.getUser(), "ORDER_STATUS_CHANGED", "ORDER", id.toString(), previous + " → " + next));
        order.assignStaff(actor);
        return toResponse(order);
    }
    @Transactional
    public OrderResponse requestCancellation(UUID userId, UUID id) {
        Customer customer = CartService.lockCustomer(customers, userId);
        CustomerOrder order = orders.findOwnedForUpdate(id, userId).orElseThrow(OrderService::notFound);
        // Áp dụng cho COD và SePay đã thanh toán; đơn SePay chưa thanh toán được SepayReconciliation hủy trực tiếp.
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
            if ("SEPAY".equals(order.getPaymentMethod())) {
                // Đơn SePay đã thanh toán: tạo khoản hoàn tiền chờ nhân viên chuyển khoản trả khách.
                Payment charge = payments.findByOrder_IdAndTypeAndAppliedToOrderTrue(id, PaymentType.PAYMENT)
                        .orElseThrow(() -> CartService.conflict("No captured payment to refund"));
                payments.save(Payment.pendingRefund(charge, clock.instant()));
                changeStatus(order, actor.getUser(), OrderStatus.REFUND_PENDING);
            } else {
                changeStatus(order, actor.getUser(), OrderStatus.CANCELLED);
            }
        } else {
            // Trạng thái trước yêu cầu hủy được lấy từ lịch sử thay vì lưu trên đơn.
            OrderStatus previous = history.findFirstByOrderIdAndNewStatusOrderByCreatedAtDesc(id, OrderStatus.CANCEL_REQUESTED)
                    .map(OrderStatusHistory::getPreviousStatus)
                    .orElseThrow(() -> CartService.conflict("Cannot determine status before cancellation request"));
            changeStatus(order, actor.getUser(), previous);
        }
        order.assignStaff(actor);
        audit.save(new AuditLog(actor.getUser(), approve ? "ORDER_CANCELLATION_APPROVED" : "ORDER_CANCELLATION_REJECTED",
                "ORDER", id.toString()));
        return toResponse(order, lines);
    }

    /**
     * Nhân viên đã chuyển khoản trả khách cho đơn SePay: REFUND_PENDING → REFUNDED.
     * Mã giao dịch ngân hàng là chứng từ; một mã chỉ dùng cho một khoản hoàn (unique index).
     */
    @Transactional
    public OrderResponse confirmRefund(UUID staffId, UUID id, String evidenceRef) {
        Staff actor = findStaff(staffId);
        CustomerOrder order = orders.findForUpdate(id).orElseThrow(OrderService::notFound);
        if (order.getStatus() != OrderStatus.REFUND_PENDING) throw CartService.conflict("Order is not waiting for a refund");
        Payment refund = payments.findByOrder_IdAndTypeAndStatus(id, PaymentType.REFUND, PaymentStatus.PENDING)
                .orElseThrow(() -> CartService.conflict("No pending refund for this order"));
        String ref = evidenceRef.trim();
        if (payments.existsByRefundEvidenceRef(ref)) throw CartService.conflict("Refund evidence reference is already used");
        refund.confirmRefund(ref, actor.getUser().getId(), clock.instant());
        try {
            // Hai nhân viên nhập cùng mã cho hai đơn cùng lúc: unique index chặn, trả 409 thay vì 500.
            payments.saveAndFlush(refund);
        } catch (DataIntegrityViolationException ex) {
            throw CartService.conflict("Refund evidence reference is already used");
        }
        changeStatus(order, actor.getUser(), OrderStatus.REFUNDED);
        order.assignStaff(actor);
        audit.save(new AuditLog(actor.getUser(), "ORDER_REFUND_CONFIRMED", "ORDER", id.toString()));
        return toResponse(order);
    }

    /** Khách xác nhận đã nhận hàng: DELIVERED → COMPLETED. Chỉ chủ đơn mới thao tác được. */
    @Transactional
    public OrderResponse confirmReceipt(UUID userId, UUID id) {
        Customer customer = CartService.lockCustomer(customers, userId);
        CustomerOrder order = orders.findOwnedForUpdate(id, userId).orElseThrow(OrderService::notFound);
        if (order.getStatus() != OrderStatus.DELIVERED) throw CartService.conflict("Order has not been delivered yet");
        order.markCompleted(clock.instant());
        history.save(new OrderStatusHistory(order, customer.getUser(), OrderStatus.DELIVERED, OrderStatus.COMPLETED));
        return toResponse(order);
    }

    /**
     * Hệ thống tự hoàn tất một đơn đã giao quá hạn (gọi từ OrderAutoCompleteJob, mỗi đơn một transaction).
     * Kiểm tra lại sau khi khóa vì khách có thể vừa tự xác nhận. Trả về true nếu đã hoàn tất.
     */
    @Transactional
    public boolean autoComplete(UUID id, Instant cutoff) {
        CustomerOrder order = orders.findForUpdate(id).orElse(null);
        if (order == null || order.getStatus() != OrderStatus.DELIVERED
                || order.getDeliveredAt() == null || order.getDeliveredAt().isAfter(cutoff)) {
            return false;
        }
        order.markCompleted(clock.instant());
        history.save(new OrderStatusHistory(order, null, OrderStatus.DELIVERED, OrderStatus.COMPLETED));
        return true;
    }

    /** Id các đơn DELIVERED quá hạn, theo lô, cho job tự hoàn tất. */
    @Transactional(readOnly = true)
    public List<UUID> overdueDeliveredIds(Instant cutoff, int limit) {
        return orders.findDeliveredBefore(OrderStatus.DELIVERED, cutoff, PageRequest.of(0, limit));
    }

    /** Thông báo cho admin: các đơn được chính khách xác nhận đã nhận hàng kể từ `since`. */
    @Transactional(readOnly = true)
    public List<ReceiptConfirmation> recentReceiptConfirmations(Instant since, int limit) {
        if (limit < 1 || limit > 100) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid limit");
        return history.findCustomerChangesSince(OrderStatus.COMPLETED, since, PageRequest.of(0, limit)).stream()
                .map(h -> new ReceiptConfirmation(h.getOrder().getId(), h.getOrder().getRecipientName(),
                        h.getOrder().getTotal(), h.getCreatedAt()))
                .toList();
    }

    /** Dùng chung cho các service khác (ShipmentService) để trả về cùng một dạng response. */
    @Transactional(readOnly = true)
    public OrderResponse view(CustomerOrder order) {
        return detailResponse(order, orderItems.findByOrderIdOrderByLineNoAsc(order.getId()));
    }

    private void changeStatus(CustomerOrder order, User actor, OrderStatus next) {
        OrderStatus previous = order.getStatus();
        order.transitionTo(next);
        history.save(new OrderStatusHistory(order, actor, previous, next));
    }
    private Staff findStaff(UUID staffId) {
        return staff.findById(staffId).orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "Staff account required"));
    }

    private OrderResponse toResponse(CustomerOrder o) {
        return toResponse(o, orderItems.findByOrderIdOrderByLineNoAsc(o.getId()));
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
        OrderResponse.ShipmentView shipment = shipments.findByOrderId(order.getId())
                .map(OrderResponse.ShipmentView::of).orElse(null);
        OrderResponse.RefundView refund = "SEPAY".equals(order.getPaymentMethod())
                ? payments.findFirstByOrder_IdAndTypeOrderByCreatedAtDescIdDesc(order.getId(), PaymentType.REFUND)
                        .map(OrderResponse.RefundView::of).orElse(null)
                : null;
        return new OrderResponse(order.getId(), order.getStatus(), order.getTotal(), order.getPaymentMethod(),
                shippingOf(order), order.getCreatedAt(), items, order.getReservedUntil(), paymentView, checkout,
                shipment, order.getDeliveredAt(), order.getCompletedAt(), refund);
    }
    private static ResponseStatusException notFound() { return new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"); }
}
