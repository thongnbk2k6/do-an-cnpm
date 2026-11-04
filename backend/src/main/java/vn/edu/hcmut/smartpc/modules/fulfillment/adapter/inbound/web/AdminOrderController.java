// REST controller for staff and admin order listing and status transitions
package vn.edu.hcmut.smartpc.modules.fulfillment.adapter.inbound.web;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import vn.edu.hcmut.smartpc.modules.commerce.api.CommerceOrderApi.OrderSnapshot;
import vn.edu.hcmut.smartpc.modules.fulfillment.application.OrderFulfillmentService;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/orders")
public class AdminOrderController {
    private final OrderFulfillmentService orderFulfillmentService;

    public AdminOrderController(OrderFulfillmentService orderFulfillmentService) { this.orderFulfillmentService = orderFulfillmentService; }

    public record UpdateOrderStatusRequest(String status) {}

    @GetMapping
    public ResponseEntity<List<OrderSnapshot>> getAllOrders() {
        return ResponseEntity.ok(orderFulfillmentService.getAllOrders());
    }

    @PatchMapping("/{orderId}/status")
    public ResponseEntity<OrderSnapshot> updateOrderStatus(@PathVariable UUID orderId, @RequestBody UpdateOrderStatusRequest request) {
        return ResponseEntity.ok(orderFulfillmentService.updateOrderStatus(orderId, request != null ? request.status() : null));
    }
}