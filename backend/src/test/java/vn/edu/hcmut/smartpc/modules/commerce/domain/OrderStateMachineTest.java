// State machine defining allowed order status transitions tests
package vn.edu.hcmut.smartpc.modules.commerce.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class OrderStateMachineTest {

    @ParameterizedTest
    @CsvSource({
        "PENDING_PAYMENT, CONFIRMED", "PENDING_PAYMENT, CANCELLED",
        "CONFIRMED, PROCESSING", "CONFIRMED, SHIPPED", "CONFIRMED, ON_HOLD", "CONFIRMED, CANCEL_REQUESTED",
        "PROCESSING, SHIPPED", "PROCESSING, ON_HOLD", "PROCESSING, CANCEL_REQUESTED",
        "ON_HOLD, PROCESSING", "ON_HOLD, CANCEL_REQUESTED",
        "CANCEL_REQUESTED, CANCELLED", "CANCEL_REQUESTED, REFUND_PENDING",
        "REFUND_PENDING, REFUNDED", "SHIPPED, DELIVERED"
    })
    @DisplayName("Should allow valid order state transitions")
    void shouldAllowValidTransitions(OrderStatus current, OrderStatus next) {
        Order order = Order.builder().status(current).build();
        assertDoesNotThrow(() -> order.transitionTo(next));
        assertEquals(next, order.getStatus());
    }

    @Test
    @DisplayName("Should allow idempotent transition to the same state")
    void shouldAllowSameStateTransition() {
        Order order = Order.builder().status(OrderStatus.CONFIRMED).build();
        assertDoesNotThrow(() -> order.transitionTo(OrderStatus.CONFIRMED));
    }

    @ParameterizedTest
    @CsvSource({
        "PENDING_PAYMENT, SHIPPED", "CONFIRMED, DELIVERED", "SHIPPED, CANCELLED"
    })
    @DisplayName("Should reject invalid state transitions")
    void shouldRejectInvalidTransitions(OrderStatus current, OrderStatus invalidNext) {
        Order order = Order.builder().status(current).build();
        assertThrows(IllegalStateException.class, () -> order.transitionTo(invalidNext));
    }

    @Test
    @DisplayName("Should correctly evaluate customer cancellation eligibility")
    void shouldEvaluateCustomerCancellationEligibility() {
        assertTrue(Order.builder().status(OrderStatus.PENDING_PAYMENT).build().canBeCancelledByCustomer());
        assertFalse(Order.builder().status(OrderStatus.SHIPPED).build().canBeCancelledByCustomer());
    }

    @Test
    @DisplayName("Should merge duplicate product quantities and calculate cart subtotal")
    void shouldCalculateCartSubtotalCorrectly() {
        UUID cpuId = UUID.randomUUID();
        Cart cart = Cart.builder().customerId(UUID.randomUUID()).build();
        cart.addItem(cpuId, 1);
        cart.addItem(cpuId, 1); // quantity = 2
        assertEquals(1, cart.getItems().size());
        assertEquals(BigDecimal.valueOf(10000000), cart.calculateSubtotal(Map.of(cpuId, BigDecimal.valueOf(5000000))));
    }
}