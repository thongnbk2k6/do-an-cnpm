// Application service orchestrating staff and admin order fulfillment workflows
package vn.edu.hcmut.smartpc.modules.fulfillment.application;

import org.springframework.stereotype.Service;
import vn.edu.hcmut.smartpc.modules.commerce.api.CommerceOrderApi;
import vn.edu.hcmut.smartpc.modules.commerce.api.CommerceOrderApi.OrderSnapshot;

import java.util.List;
import java.util.UUID;

@Service
public class OrderFulfillmentService {
    private final CommerceOrderApi commerceOrderApi;

    public OrderFulfillmentService(CommerceOrderApi commerceOrderApi) {
        this.commerceOrderApi = commerceOrderApi;
    }

    public List<OrderSnapshot> getAllOrders() {
        return commerceOrderApi.getAllOrders();
    }

    public OrderSnapshot updateOrderStatus(UUID orderId, String nextStatus) {
        if (nextStatus == null || nextStatus.isBlank()) {
            throw new IllegalArgumentException("Target order status is required");
        }
        return commerceOrderApi.transitionOrderStatus(orderId, nextStatus);
    }
}