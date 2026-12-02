package com.example.backend.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.example.backend.entity.*;
import com.example.backend.repository.*;
import jakarta.persistence.EntityManager;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

class ShipmentServiceTest {
    private static final Instant NOW = Instant.parse("2026-12-01T08:00:00Z");

    private final CustomerOrderRepository orders = mock(CustomerOrderRepository.class);
    private final ShipmentRepository shipments = mock(ShipmentRepository.class);
    private final StaffRepository staffRepo = mock(StaffRepository.class);
    private final PaymentRepository payments = mock(PaymentRepository.class);
    private final OrderItemRepository orderItems = mock(OrderItemRepository.class);
    private final ProductRepository products = mock(ProductRepository.class);
    private final OrderStatusHistoryRepository history = mock(OrderStatusHistoryRepository.class);
    private final ShipmentService service = new ShipmentService(orders, shipments, staffRepo, payments, orderItems,
            products, history, mock(EntityManager.class), mock(OrderService.class), Clock.fixed(NOW, ZoneOffset.UTC));

    private final UUID staffId = UUID.randomUUID();
    private Staff staff;

    @BeforeEach
    void setUp() {
        staff = new Staff(new User(staffId, "staff@example.test", "Staff", "x", Role.STAFF), Set.of());
        when(staffRepo.findById(staffId)).thenReturn(Optional.of(staff));
    }

    private CustomerOrder codOrder(OrderStatus status) {
        CustomerOrder order = new CustomerOrder(null, 300L, "An", "123", "Street", "Ward", "Province", NOW);
        order.transitionTo(status);
        when(orders.findForUpdate(order.getId())).thenReturn(Optional.of(order));
        return order;
    }

    private CustomerOrder sepayOrder(OrderStatus status, Payment[] chargeOut) {
        CustomerOrder order = CustomerOrder.pendingSepay(null, 300L, "An", "123", "Street", "Ward", "Province",
                NOW, NOW.plusSeconds(900), UUID.randomUUID());
        Payment charge = Payment.pendingSepay(order, NOW);
        charge.recordCapture("SEPAY-ORDER", "TX-1", true, NOW);
        chargeOut[0] = charge;
        order.transitionTo(status);
        when(orders.findForUpdate(order.getId())).thenReturn(Optional.of(order));
        return order;
    }

    private Shipment shipmentFor(CustomerOrder order, Shipment.Status status) {
        Shipment shipment = new Shipment(order, "GHN", "GHN123", NOW);
        if (status != Shipment.Status.PENDING) shipment.markInTransit(NOW);
        if (status == Shipment.Status.DELIVERY_FAILED) shipment.markFailed();
        when(shipments.findByOrderId(order.getId())).thenReturn(Optional.of(shipment));
        return shipment;
    }

    private static void assertStatus(HttpStatus expected, Runnable action) {
        var error = assertThrows(ResponseStatusException.class, action::run);
        assertEquals(expected, error.getStatusCode());
    }

    private OrderStatusHistory lastHistory() {
        var captor = ArgumentCaptor.forClass(OrderStatusHistory.class);
        verify(history, atLeastOnce()).save(captor.capture());
        return captor.getValue();
    }

    // ---------- create ----------

    @Test
    void createsShipmentForProcessingOrder() {
        CustomerOrder order = codOrder(OrderStatus.PROCESSING);
        when(shipments.findByOrderId(order.getId())).thenReturn(Optional.empty());

        service.create(staffId, order.getId(), " GHN ", " GHN123 ");

        var captor = ArgumentCaptor.forClass(Shipment.class);
        verify(shipments).save(captor.capture());
        assertEquals("GHN", captor.getValue().getCarrier());
        assertEquals("GHN123", captor.getValue().getTrackingNumber());
        assertEquals(Shipment.Status.PENDING, captor.getValue().getStatus());
        assertEquals(OrderStatus.READY_TO_SHIP, order.getStatus());
        assertSame(staff, order.getStaff());
        OrderStatusHistory entry = lastHistory();
        assertEquals(OrderStatus.PROCESSING, entry.getPreviousStatus());
        assertEquals(OrderStatus.READY_TO_SHIP, entry.getNewStatus());
        assertSame(staff.getUser(), entry.getChangedBy());
    }

    @Test
    void rejectsShipmentCreationInWrongStateOrTwice() {
        CustomerOrder confirmed = codOrder(OrderStatus.CONFIRMED);
        assertStatus(HttpStatus.CONFLICT, () -> service.create(staffId, confirmed.getId(), "GHN", "1"));

        CustomerOrder processing = codOrder(OrderStatus.PROCESSING);
        shipmentFor(processing, Shipment.Status.PENDING);
        assertStatus(HttpStatus.CONFLICT, () -> service.create(staffId, processing.getId(), "GHN", "1"));
        assertEquals(OrderStatus.PROCESSING, processing.getStatus());
        verify(shipments, never()).save(any());
    }

    @Test
    void rejectsBlankTrackingAndNonStaff() {
        CustomerOrder order = codOrder(OrderStatus.PROCESSING);
        when(shipments.findByOrderId(order.getId())).thenReturn(Optional.empty());
        assertStatus(HttpStatus.BAD_REQUEST, () -> service.create(staffId, order.getId(), "GHN", "  "));
        assertStatus(HttpStatus.FORBIDDEN, () -> service.create(UUID.randomUUID(), order.getId(), "GHN", "1"));
        assertStatus(HttpStatus.NOT_FOUND, () -> service.create(staffId, UUID.randomUUID(), "GHN", "1"));
    }

    // ---------- pickup / deliver ----------

    @Test
    void pickupMovesOrderToShipping() {
        CustomerOrder order = codOrder(OrderStatus.READY_TO_SHIP);
        Shipment shipment = shipmentFor(order, Shipment.Status.PENDING);

        service.pickup(staffId, order.getId());

        assertEquals(OrderStatus.SHIPPING, order.getStatus());
        assertEquals(Shipment.Status.IN_TRANSIT, shipment.getStatus());
        assertEquals(NOW, shipment.getShippedAt());
    }

    @Test
    void deliveringCodOrderCollectsThePayment() {
        CustomerOrder order = codOrder(OrderStatus.SHIPPING);
        Shipment shipment = shipmentFor(order, Shipment.Status.IN_TRANSIT);
        Payment cod = Payment.cashOnDelivery(order, NOW);
        when(payments.findByOrder_IdAndTypeAndStatus(order.getId(), PaymentType.PAYMENT, PaymentStatus.PENDING))
                .thenReturn(Optional.of(cod));

        service.deliver(staffId, order.getId());

        assertEquals(OrderStatus.DELIVERED, order.getStatus());
        assertEquals(NOW, order.getDeliveredAt());
        assertEquals(Shipment.Status.DELIVERED, shipment.getStatus());
        assertEquals(PaymentStatus.SUCCESS, cod.getStatus());
        assertEquals(OrderStatus.DELIVERED, lastHistory().getNewStatus());
    }

    @Test
    void deliveringSepayOrderLeavesPaymentAlone() {
        Payment[] charge = new Payment[1];
        CustomerOrder order = sepayOrder(OrderStatus.SHIPPING, charge);
        shipmentFor(order, Shipment.Status.IN_TRANSIT);

        service.deliver(staffId, order.getId());

        assertEquals(OrderStatus.DELIVERED, order.getStatus());
        verifyNoInteractions(payments);
    }

    @Test
    void cannotDeliverBeforePickup() {
        CustomerOrder order = codOrder(OrderStatus.READY_TO_SHIP);
        Shipment shipment = shipmentFor(order, Shipment.Status.PENDING);

        assertStatus(HttpStatus.CONFLICT, () -> service.deliver(staffId, order.getId()));
        assertEquals(OrderStatus.READY_TO_SHIP, order.getStatus());
        assertEquals(Shipment.Status.PENDING, shipment.getStatus());
        verify(history, never()).save(any());
    }

    // ---------- fail / retry / return ----------

    @Test
    void failedDeliveryCanBeRetried() {
        CustomerOrder order = codOrder(OrderStatus.SHIPPING);
        Shipment shipment = shipmentFor(order, Shipment.Status.IN_TRANSIT);

        service.fail(staffId, order.getId());
        assertEquals(OrderStatus.DELIVERY_FAILED, order.getStatus());
        assertEquals(1, shipment.getFailedAttempts());

        service.retry(staffId, order.getId());
        assertEquals(OrderStatus.SHIPPING, order.getStatus());
        assertEquals(Shipment.Status.IN_TRANSIT, shipment.getStatus());
    }

    @Test
    void returnedCodOrderRestocksAndCancelsPayment() {
        CustomerOrder order = codOrder(OrderStatus.DELIVERY_FAILED);
        Shipment shipment = shipmentFor(order, Shipment.Status.DELIVERY_FAILED);
        Product cpu = product(5), ram = product(1);
        when(orderItems.findByOrderId(order.getId()))
                .thenReturn(List.of(new OrderItem(order, 1, cpu, 2), new OrderItem(order, 2, ram, 3)));
        Payment cod = Payment.cashOnDelivery(order, NOW);
        when(payments.findByOrder_IdAndTypeAndStatus(order.getId(), PaymentType.PAYMENT, PaymentStatus.PENDING))
                .thenReturn(Optional.of(cod));

        service.receiveReturn(staffId, order.getId());

        assertEquals(7, cpu.getQuantity());
        assertEquals(4, ram.getQuantity());
        assertEquals(PaymentStatus.CANCELLED, cod.getStatus());
        assertEquals(Shipment.Status.RETURNED, shipment.getStatus());
        assertEquals(OrderStatus.RETURNED, order.getStatus());
    }

    @Test
    void returnedSepayOrderRestocksAndOpensARefund() {
        Payment[] charge = new Payment[1];
        CustomerOrder order = sepayOrder(OrderStatus.DELIVERY_FAILED, charge);
        shipmentFor(order, Shipment.Status.DELIVERY_FAILED);
        Product cpu = product(5);
        when(orderItems.findByOrderId(order.getId())).thenReturn(List.of(new OrderItem(order, 1, cpu, 2)));
        when(payments.findByOrder_IdAndTypeAndAppliedToOrderTrue(order.getId(), PaymentType.PAYMENT))
                .thenReturn(Optional.of(charge[0]));

        service.receiveReturn(staffId, order.getId());

        assertEquals(7, cpu.getQuantity());
        var captor = ArgumentCaptor.forClass(Payment.class);
        verify(payments).save(captor.capture());
        assertEquals(PaymentType.REFUND, captor.getValue().getType());
        assertEquals(PaymentStatus.PENDING, captor.getValue().getStatus());
        assertEquals(300L, captor.getValue().getAmount());
        assertEquals(OrderStatus.REFUND_PENDING, order.getStatus());
    }

    @Test
    void cannotReturnAnOrderThatIsStillShipping() {
        CustomerOrder order = codOrder(OrderStatus.SHIPPING);
        shipmentFor(order, Shipment.Status.IN_TRANSIT);

        assertStatus(HttpStatus.CONFLICT, () -> service.receiveReturn(staffId, order.getId()));
        verifyNoInteractions(products);
        assertEquals(OrderStatus.SHIPPING, order.getStatus());
    }

    private Product product(int stock) {
        Product product = new Product(UUID.randomUUID(), "SKU-" + UUID.randomUUID(), "P", "B", null, 100L, stock,
                null, new Category(UUID.randomUUID(), "C", "Cat"), Map.of());
        when(products.findForUpdate(product.getId())).thenReturn(Optional.of(product));
        return product;
    }
}
