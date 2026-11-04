// Application service handling checkout preview, order creation and order queries
package vn.edu.hcmut.smartpc.modules.commerce.application;

import org.springframework.stereotype.Service;
import vn.edu.hcmut.smartpc.modules.commerce.api.CommerceOrderApi;
import vn.edu.hcmut.smartpc.modules.commerce.application.port.out.CartRepository;
import vn.edu.hcmut.smartpc.modules.commerce.application.port.out.CatalogPort;
import vn.edu.hcmut.smartpc.modules.commerce.application.port.out.CatalogPort.ProductSnapshot;
import vn.edu.hcmut.smartpc.modules.commerce.application.port.out.OrderRepository;
import vn.edu.hcmut.smartpc.modules.commerce.domain.Cart;
import vn.edu.hcmut.smartpc.modules.commerce.domain.CartItem;
import vn.edu.hcmut.smartpc.modules.commerce.domain.Order;
import vn.edu.hcmut.smartpc.modules.commerce.domain.OrderItem;
import vn.edu.hcmut.smartpc.modules.commerce.domain.OrderStatus;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

@Service
public class CheckoutService implements CommerceOrderApi {

    private final CartRepository cartRepository;
    private final OrderRepository orderRepository;
    private final CatalogPort catalogPort;
    private final AtomicInteger orderSequence = new AtomicInteger(1);

    public CheckoutService(CartRepository cartRepository, OrderRepository orderRepository, CatalogPort catalogPort) {
        this.cartRepository = cartRepository;
        this.orderRepository = orderRepository;
        this.catalogPort = catalogPort;
    }

    public record PlaceOrderCommand(UUID customerId, String shippingAddress, String paymentMethod, String promotionCode, BigDecimal confirmedTotal) {}

    public synchronized Order placeOrder(PlaceOrderCommand command) {
        Cart cart = cartRepository.findByCustomerId(command.customerId())
                .orElseThrow(() -> new IllegalArgumentException("Shopping cart is empty"));

        // By emptying the cart at the end, any duplicate requests will safely fail here (Idempotency replacement)
        if (cart.getItems().isEmpty()) {
            throw new IllegalStateException("Cart is already empty. Duplicate checkout prevented.");
        }

        Set<UUID> productIds = cart.getItems().stream().map(CartItem::getProductId).collect(Collectors.toSet());
        Map<UUID, ProductSnapshot> products = catalogPort.findProductsByIds(productIds);

        BigDecimal total = BigDecimal.ZERO;
        List<OrderItem> orderItems = new ArrayList<>();
        int lineNo = 1;

        for (CartItem cartItem : cart.getItems()) {
            ProductSnapshot product = products.get(cartItem.getProductId());
            if (product == null || !product.active() || product.availableQuantity() < cartItem.getQuantity()) {
                throw new IllegalStateException("PRICE_OR_STOCK_CHANGED: Product unavailable or insufficient stock for " + cartItem.getProductId());
            }
            BigDecimal lineTotal = product.price().multiply(BigDecimal.valueOf(cartItem.getQuantity()));
            total = total.add(lineTotal);

            orderItems.add(OrderItem.builder().id(UUID.randomUUID()).lineNo(lineNo++).productId(product.id()).sku(product.sku()).productName(product.name()).quantity(cartItem.getQuantity()).unitPrice(product.price()).build());
        }

        if (command.confirmedTotal() != null && total.compareTo(command.confirmedTotal()) != 0) {
            throw new IllegalStateException("PRICE_OR_STOCK_CHANGED: Confirmed total does not match current catalog prices");
        }

        OrderStatus initialStatus = "COD".equalsIgnoreCase(command.paymentMethod()) ? OrderStatus.CONFIRMED : OrderStatus.PENDING_PAYMENT;
        OffsetDateTime reservedUntil = (initialStatus == OrderStatus.PENDING_PAYMENT) ? OffsetDateTime.now().plusMinutes(15) : null;
        String orderNumber = String.format("SPB-2026-%04d", orderSequence.getAndIncrement());

        Order order = Order.builder()
                .id(UUID.randomUUID())
                .orderNumber(orderNumber)
                .customerId(command.customerId())
                .status(initialStatus)
                .total(total)
                .shippingAddress(command.shippingAddress())
                .createdAt(OffsetDateTime.now())
                .reservedUntil(reservedUntil)
                .items(orderItems)
                .build();

        for (OrderItem item : orderItems) { item.setOrder(order); }
        Order savedOrder = orderRepository.save(order);

        cart.clear();
        cartRepository.save(cart);

        return savedOrder;
    }

    public List<Order> getCustomerOrders(UUID customerId) {
        return orderRepository.findByCustomerId(customerId);
    }

    public Order getCustomerOrderDetail(UUID customerId, UUID orderId) {
        Order order = orderRepository.findById(orderId).orElseThrow(() -> new IllegalArgumentException("Order not found: " + orderId));
        if (!order.getCustomerId().equals(customerId)) throw new SecurityException("Access denied to order: " + orderId);
        return order;
    }

    @Override
    public List<OrderSnapshot> getAllOrders() {
        return orderRepository.findAll().stream().map(this::toOrderSnapshot).toList();
    }

    @Override
    public OrderSnapshot transitionOrderStatus(UUID orderId, String nextStatusName) {
        Order order = orderRepository.findById(orderId).orElseThrow(() -> new IllegalArgumentException("Order not found: " + orderId));
        OrderStatus nextStatus;
        try { nextStatus = OrderStatus.valueOf(nextStatusName); } 
        catch (IllegalArgumentException ex) { throw new IllegalArgumentException("Invalid order status: " + nextStatusName); }
        
        order.transitionTo(nextStatus);
        return toOrderSnapshot(orderRepository.save(order));
    }

    private OrderSnapshot toOrderSnapshot(Order order) {
        List<OrderItemSnapshot> items = order.getItems().stream().map(item -> new OrderItemSnapshot(item.getId(), item.getLineNo(), item.getProductId(), item.getSku(), item.getProductName(), item.getQuantity(), item.getUnitPrice(), item.calculateLineTotal())).toList();
        return new OrderSnapshot(order.getId(), order.getOrderNumber(), order.getCustomerId(), order.getStatus().name(), order.getTotal(), order.getShippingAddress(), order.getCreatedAt(), order.getReservedUntil(), items);
    }
}