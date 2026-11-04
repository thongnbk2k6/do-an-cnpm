// REST controller for checkout previews, order placement and customer order queries
package vn.edu.hcmut.smartpc.modules.commerce.adapter.inbound.web;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import vn.edu.hcmut.smartpc.modules.commerce.application.CheckoutService;
import vn.edu.hcmut.smartpc.modules.commerce.application.CheckoutService.PlaceOrderCommand;
import vn.edu.hcmut.smartpc.modules.commerce.domain.Order;
import vn.edu.hcmut.smartpc.modules.commerce.domain.OrderItem;
import vn.edu.hcmut.smartpc.modules.commerce.domain.OrderStatus;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
public class OrderController {
    private final CheckoutService checkoutService;

    public OrderController(CheckoutService checkoutService) { this.checkoutService = checkoutService; }

    public record ShippingAddressDto(String recipientName, String phone, String street, String ward, String province) {
        public String formatAsString() { return recipientName + " - " + phone + ", " + street + ", " + ward + ", " + province; }
    }
    
    public record PlaceOrderRequest(ShippingAddressDto shippingAddress, String paymentMethod, String promotionCode, BigDecimal confirmedTotal) {}

    public record OrderItemResponse(UUID id, Integer lineNo, UUID productId, String sku, String productName, Integer quantity, BigDecimal unitPrice, BigDecimal lineTotal) {
        public static OrderItemResponse fromDomain(OrderItem item) {
            return new OrderItemResponse(item.getId(), item.getLineNo(), item.getProductId(), item.getSku(), item.getProductName(), item.getQuantity(), item.getUnitPrice(), item.calculateLineTotal());
        }
    }

    public record OrderResponse(UUID id, String orderNumber, UUID customerId, OrderStatus status, BigDecimal total, String shippingAddress, OffsetDateTime createdAt, OffsetDateTime reservedUntil, List<OrderItemResponse> items) {
        public static OrderResponse fromDomain(Order order) {
            List<OrderItemResponse> itemResponses = order.getItems().stream().map(OrderItemResponse::fromDomain).toList();
            return new OrderResponse(order.getId(), order.getOrderNumber(), order.getCustomerId(), order.getStatus(), order.getTotal(), order.getShippingAddress(), order.getCreatedAt(), order.getReservedUntil(), itemResponses);
        }
    }

    @PostMapping("/orders")
    public ResponseEntity<OrderResponse> placeOrder(@RequestHeader("X-Customer-Id") UUID customerId, @RequestBody PlaceOrderRequest request) {
        String addressStr = request.shippingAddress() != null ? request.shippingAddress().formatAsString() : "";
        PlaceOrderCommand command = new PlaceOrderCommand(customerId, addressStr, request.paymentMethod(), request.promotionCode(), request.confirmedTotal());
        return ResponseEntity.status(HttpStatus.CREATED).body(OrderResponse.fromDomain(checkoutService.placeOrder(command)));
    }

    @GetMapping("/orders")
    public ResponseEntity<List<OrderResponse>> getCustomerOrders(@RequestHeader("X-Customer-Id") UUID customerId) {
        return ResponseEntity.ok(checkoutService.getCustomerOrders(customerId).stream().map(OrderResponse::fromDomain).toList());
    }

    @GetMapping("/orders/{orderId}")
    public ResponseEntity<OrderResponse> getCustomerOrderDetail(@RequestHeader("X-Customer-Id") UUID customerId, @PathVariable UUID orderId) {
        return ResponseEntity.ok(OrderResponse.fromDomain(checkoutService.getCustomerOrderDetail(customerId, orderId)));
    }
}