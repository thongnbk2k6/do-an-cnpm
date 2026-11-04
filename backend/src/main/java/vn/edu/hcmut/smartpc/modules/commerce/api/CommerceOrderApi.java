// Public boundary for other backend modules
package vn.edu.hcmut.smartpc.modules.commerce.api;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public interface CommerceOrderApi {
    record OrderItemSnapshot(UUID id, Integer lineNo, UUID productId, String sku, String productName, Integer quantity, BigDecimal unitPrice, BigDecimal lineTotal) {}
    record OrderSnapshot(UUID id, String orderNumber, UUID customerId, String status, BigDecimal total, String shippingAddress, OffsetDateTime createdAt, OffsetDateTime reservedUntil, List<OrderItemSnapshot> items) {}
    List<OrderSnapshot> getAllOrders();
    OrderSnapshot transitionOrderStatus(UUID orderId, String nextStatus);
}