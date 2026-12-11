package com.example.backend.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.example.backend.entity.*;
import com.example.backend.integration.sepay.SepayCheckoutSigner;
import com.example.backend.integration.sepay.SepayProperties;
import com.example.backend.repository.*;
import jakarta.persistence.EntityManager;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** OrderService: khách xác nhận nhận hàng, tự hoàn tất, và chặn hủy / nhảy trạng thái khi đang giao. */
class OrderDeliveryLifecycleTest {
    private static final Instant NOW = Instant.parse("2026-12-08T08:00:00Z");

    private final CustomerRepository customers = mock(CustomerRepository.class);
    private final StaffRepository staffRepo = mock(StaffRepository.class);
    private final CustomerOrderRepository orders = mock(CustomerOrderRepository.class);
    private final OrderStatusHistoryRepository history = mock(OrderStatusHistoryRepository.class);
    private final OrderService service = new OrderService(mock(CartService.class), mock(CartItemRepository.class),
            customers, staffRepo, mock(PaymentRepository.class), history, mock(ProductRepository.class), orders,
            mock(OrderItemRepository.class), mock(EntityManager.class), mock(InventoryService.class),
            Clock.fixed(NOW, ZoneOffset.UTC), mock(SepayProperties.class), mock(SepayCheckoutSigner.class), mock(ShipmentRepository.class),
            mock(PricingService.class), mock(FlashSaleGate.class), mock(AuditLogRepository.class));

    private final UUID userId = UUID.randomUUID();
    private final Customer customer =
            new Customer(new User(userId, "c@example.test", "Customer", "x", Role.CUSTOMER), null);

    private CustomerOrder deliveredOrder(Instant deliveredAt) {
        CustomerOrder order = new CustomerOrder(customer, 300L, "An", "123", "Street", "Ward", "Province", NOW);
        order.transitionTo(OrderStatus.SHIPPING);
        order.markDelivered(deliveredAt);
        return order;
    }

    private void ownedBy(CustomerOrder order) {
        when(customers.findForUpdate(userId)).thenReturn(Optional.of(customer));
        when(orders.findOwnedForUpdate(order.getId(), userId)).thenReturn(Optional.of(order));
    }

    // ---------- confirmReceipt ----------

    @Test
    void customerConfirmsReceiptOfDeliveredOrder() {
        CustomerOrder order = deliveredOrder(NOW.minusSeconds(3600));
        ownedBy(order);

        service.confirmReceipt(userId, order.getId());

        assertEquals(OrderStatus.COMPLETED, order.getStatus());
        assertEquals(NOW, order.getCompletedAt());
        var captor = ArgumentCaptor.forClass(OrderStatusHistory.class);
        verify(history).save(captor.capture());
        assertEquals(OrderStatus.DELIVERED, captor.getValue().getPreviousStatus());
        assertEquals(OrderStatus.COMPLETED, captor.getValue().getNewStatus());
        assertSame(customer.getUser(), captor.getValue().getChangedBy());
    }

    @Test
    void cannotConfirmReceiptBeforeDelivery() {
        CustomerOrder order = new CustomerOrder(customer, 300L, "An", "123", "Street", "Ward", "Province", NOW);
        order.transitionTo(OrderStatus.SHIPPING);
        ownedBy(order);

        var error = assertThrows(ResponseStatusException.class, () -> service.confirmReceipt(userId, order.getId()));
        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        assertEquals(OrderStatus.SHIPPING, order.getStatus());
        verify(history, never()).save(any());
    }

    @Test
    void cannotConfirmSomeoneElsesOrder() {
        when(customers.findForUpdate(userId)).thenReturn(Optional.of(customer));
        UUID foreignOrder = UUID.randomUUID();
        when(orders.findOwnedForUpdate(foreignOrder, userId)).thenReturn(Optional.empty());

        var error = assertThrows(ResponseStatusException.class, () -> service.confirmReceipt(userId, foreignOrder));
        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
    }

    // ---------- autoComplete ----------

    @Test
    void autoCompletesOverdueDeliveredOrderAsSystem() {
        CustomerOrder order = deliveredOrder(NOW.minus(Duration.ofDays(8)));
        when(orders.findForUpdate(order.getId())).thenReturn(Optional.of(order));

        assertTrue(service.autoComplete(order.getId(), NOW.minus(Duration.ofDays(7))));

        assertEquals(OrderStatus.COMPLETED, order.getStatus());
        var captor = ArgumentCaptor.forClass(OrderStatusHistory.class);
        verify(history).save(captor.capture());
        assertNull(captor.getValue().getChangedBy());
    }

    @Test
    void autoCompleteSkipsOrdersNotYetDueOrAlreadyConfirmed() {
        Instant cutoff = NOW.minus(Duration.ofDays(7));
        CustomerOrder recent = deliveredOrder(NOW.minus(Duration.ofDays(1)));
        CustomerOrder confirmed = deliveredOrder(NOW.minus(Duration.ofDays(8)));
        confirmed.markCompleted(NOW.minusSeconds(10));
        when(orders.findForUpdate(recent.getId())).thenReturn(Optional.of(recent));
        when(orders.findForUpdate(confirmed.getId())).thenReturn(Optional.of(confirmed));

        assertFalse(service.autoComplete(recent.getId(), cutoff));
        assertFalse(service.autoComplete(confirmed.getId(), cutoff));
        assertFalse(service.autoComplete(UUID.randomUUID(), cutoff));

        assertEquals(OrderStatus.DELIVERED, recent.getStatus());
        assertEquals(NOW.minusSeconds(10), confirmed.getCompletedAt());
        verify(history, never()).save(any());
    }

    // ---------- chặn hủy và nhảy trạng thái ----------

    @ParameterizedTest
    @EnumSource(value = OrderStatus.class,
            names = {"READY_TO_SHIP", "SHIPPING", "DELIVERY_FAILED", "DELIVERED", "COMPLETED", "RETURNED"})
    void customerCannotCancelOnceShippingStarted(OrderStatus status) {
        CustomerOrder order = new CustomerOrder(customer, 300L, "An", "123", "Street", "Ward", "Province", NOW);
        order.transitionTo(status);
        ownedBy(order);

        var error = assertThrows(ResponseStatusException.class,
                () -> service.requestCancellation(userId, order.getId()));
        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        assertEquals(status, order.getStatus());
    }

    @ParameterizedTest
    @EnumSource(value = OrderStatus.class,
            names = {"READY_TO_SHIP", "SHIPPING", "DELIVERED", "COMPLETED", "RETURNED"})
    void staffCannotSkipTheShipmentFlowThroughUpdateStatus(OrderStatus target) {
        UUID staffId = UUID.randomUUID();
        when(staffRepo.findById(staffId)).thenReturn(Optional.of(
                new Staff(new User(staffId, "s@example.test", "Staff", "x", Role.STAFF), Set.of())));
        CustomerOrder order = new CustomerOrder(customer, 300L, "An", "123", "Street", "Ward", "Province", NOW);
        order.transitionTo(OrderStatus.PROCESSING);
        when(orders.findForUpdate(order.getId())).thenReturn(Optional.of(order));

        var error = assertThrows(ResponseStatusException.class,
                () -> service.updateStatus(staffId, order.getId(), target));
        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        assertEquals(OrderStatus.PROCESSING, order.getStatus());
    }
}
