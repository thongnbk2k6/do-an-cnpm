// State machine defining allowed order status transitions
package vn.edu.hcmut.smartpc.modules.commerce.domain;

import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

public class OrderStateMachine {
    private static final Map<OrderStatus, Set<OrderStatus>> VALID_TRANSITIONS = Map.of(
        OrderStatus.PENDING_PAYMENT, EnumSet.of(OrderStatus.CONFIRMED, OrderStatus.CANCELLED),
        OrderStatus.CONFIRMED, EnumSet.of(OrderStatus.PROCESSING, OrderStatus.SHIPPED, OrderStatus.ON_HOLD, OrderStatus.CANCEL_REQUESTED),
        OrderStatus.PROCESSING, EnumSet.of(OrderStatus.SHIPPED, OrderStatus.ON_HOLD, OrderStatus.CANCEL_REQUESTED),
        OrderStatus.ON_HOLD, EnumSet.of(OrderStatus.PROCESSING, OrderStatus.CANCEL_REQUESTED),
        OrderStatus.CANCEL_REQUESTED, EnumSet.of(OrderStatus.CANCELLED, OrderStatus.REFUND_PENDING),
        OrderStatus.REFUND_PENDING, EnumSet.of(OrderStatus.REFUNDED),
        OrderStatus.SHIPPED, EnumSet.of(OrderStatus.DELIVERED)
    );

    public static boolean isValidTransition(OrderStatus currentStatus, OrderStatus nextStatus) {
        if (currentStatus == nextStatus) {
            return true; 
        }
        Set<OrderStatus> allowedNextStates = VALID_TRANSITIONS.get(currentStatus);
        return allowedNextStates != null && allowedNextStates.contains(nextStatus);
    }
}