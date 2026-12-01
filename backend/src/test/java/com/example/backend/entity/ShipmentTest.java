package com.example.backend.entity;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class ShipmentTest {
    private static final Instant T0 = Instant.parse("2026-12-01T08:00:00Z");

    private static Shipment newShipment() {
        return new Shipment(new CustomerOrder(null, 100L, "An", "123", "Street", "Ward", "Province", T0),
                "GHN", "GHN123", T0);
    }

    @Test
    void movesThroughHappyPathAndRecordsTimestamps() {
        Shipment shipment = newShipment();
        assertEquals(Shipment.Status.PENDING, shipment.getStatus());
        assertEquals(T0, shipment.getCreatedAt());

        shipment.markInTransit(T0.plusSeconds(60));
        assertEquals(Shipment.Status.IN_TRANSIT, shipment.getStatus());
        assertEquals(T0.plusSeconds(60), shipment.getShippedAt());

        shipment.markDelivered(T0.plusSeconds(120));
        assertEquals(Shipment.Status.DELIVERED, shipment.getStatus());
        assertEquals(T0.plusSeconds(120), shipment.getDeliveredAt());
    }

    @Test
    void retryKeepsFirstPickupTimeAndCountsFailures() {
        Shipment shipment = newShipment();
        shipment.markInTransit(T0.plusSeconds(60));
        shipment.markFailed();
        assertEquals(Shipment.Status.DELIVERY_FAILED, shipment.getStatus());
        assertEquals(1, shipment.getFailedAttempts());

        shipment.markInTransit(T0.plusSeconds(600));
        shipment.markFailed();
        assertEquals(2, shipment.getFailedAttempts());
        assertEquals(T0.plusSeconds(60), shipment.getShippedAt());

        shipment.markReturned(T0.plusSeconds(900));
        assertEquals(Shipment.Status.RETURNED, shipment.getStatus());
        assertEquals(T0.plusSeconds(900), shipment.getReturnedAt());
    }

    @Test
    void rejectsInvalidTransitions() {
        Shipment shipment = newShipment();
        assertThrows(IllegalStateException.class, () -> shipment.markDelivered(T0));
        assertThrows(IllegalStateException.class, shipment::markFailed);
        assertThrows(IllegalStateException.class, () -> shipment.markReturned(T0));

        shipment.markInTransit(T0);
        assertThrows(IllegalStateException.class, () -> shipment.markReturned(T0));
        assertThrows(IllegalStateException.class, () -> shipment.updateTracking("GHTK", "X1"));

        shipment.markDelivered(T0);
        assertThrows(IllegalStateException.class, () -> shipment.markInTransit(T0));
        assertThrows(IllegalStateException.class, shipment::markFailed);
    }

    @Test
    void trackingCanBeCorrectedOnlyBeforePickup() {
        Shipment shipment = newShipment();
        shipment.updateTracking("GHTK", "GHTK999");
        assertEquals("GHTK", shipment.getCarrier());
        assertEquals("GHTK999", shipment.getTrackingNumber());
    }

    @Test
    void orderDeliveryAndCompletionRequireTheRightStatus() {
        CustomerOrder order = new CustomerOrder(null, 100L, "An", "123", "Street", "Ward", "Province", T0);
        assertThrows(IllegalStateException.class, () -> order.markDelivered(T0));
        assertThrows(IllegalStateException.class, () -> order.markCompleted(T0));

        order.transitionTo(OrderStatus.SHIPPING);
        order.markDelivered(T0.plusSeconds(5));
        assertEquals(OrderStatus.DELIVERED, order.getStatus());
        assertEquals(T0.plusSeconds(5), order.getDeliveredAt());

        order.markCompleted(T0.plusSeconds(10));
        assertEquals(OrderStatus.COMPLETED, order.getStatus());
        assertEquals(T0.plusSeconds(10), order.getCompletedAt());
    }

    @Test
    void codPaymentCanBeCollectedOrCancelledOnlyOnce() {
        CustomerOrder order = new CustomerOrder(null, 100L, "An", "123", "Street", "Ward", "Province", T0);
        Payment collected = Payment.cashOnDelivery(order, T0);
        collected.markCodCollected(T0);
        assertEquals(PaymentStatus.SUCCESS, collected.getStatus());
        assertThrows(IllegalStateException.class, () -> collected.cancelCod(T0));

        Payment cancelled = Payment.cashOnDelivery(order, T0);
        cancelled.cancelCod(T0);
        assertEquals(PaymentStatus.CANCELLED, cancelled.getStatus());
        assertThrows(IllegalStateException.class, () -> cancelled.markCodCollected(T0));
    }
}
