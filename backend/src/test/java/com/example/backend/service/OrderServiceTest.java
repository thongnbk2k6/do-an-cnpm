package com.example.backend.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import com.example.backend.dto.order.*;
import com.example.backend.entity.*;
import com.example.backend.integration.sepay.SepayCheckoutSigner;
import com.example.backend.integration.sepay.SepayProperties;
import com.example.backend.repository.*;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

class OrderServiceTest {
    @Test
    void rejectsChangedTotalBeforeCreatingOrderOrReducingStock() {
        assertCheckoutRejected(100L, 0L, "PRICE_OR_STOCK_CHANGED: review the current cart");
    }

    @Test
    void rejectsPurchaseWhenRemainingStockIsReserved() {
        assertCheckoutRejected(200L, 2L, "Product unavailable or stock changed");
    }

    private void assertCheckoutRejected(long confirmedTotal, long reservedQuantity, String reason) {
        CartService carts = mock(CartService.class);
        CartItemRepository cartItems = mock(CartItemRepository.class);
        ProductRepository products = mock(ProductRepository.class);
        CustomerOrderRepository orders = mock(CustomerOrderRepository.class);
        OrderItemRepository orderItems = mock(OrderItemRepository.class);
        EntityManager entityManager = mock(EntityManager.class);
        Instant now = Instant.parse("2026-11-20T08:00:00Z");
        OrderService service = new OrderService(carts, cartItems, mock(CustomerRepository.class),
                mock(StaffRepository.class), mock(PaymentRepository.class), mock(OrderStatusHistoryRepository.class),
                products, orders, orderItems, entityManager, new InventoryService(orderItems),
                Clock.fixed(now, ZoneOffset.UTC), mock(SepayProperties.class), mock(SepayCheckoutSigner.class), mock(ShipmentRepository.class),
                new PricingService(mock(com.example.backend.repository.FlashSaleItemRepository.class)), mock(FlashSaleGate.class),
                mock(com.example.backend.repository.AuditLogRepository.class));
        UUID userId = UUID.randomUUID(), cartId = UUID.randomUUID(), productId = UUID.randomUUID();
        Cart cart = mock(Cart.class);
        CartItem item = mock(CartItem.class);
        Product product = mock(Product.class);
        when(carts.getOrCreateLocked(userId)).thenReturn(cart);
        when(cart.getId()).thenReturn(cartId);
        when(cartItems.findByCartId(cartId)).thenReturn(List.of(item));
        when(item.getProduct()).thenReturn(product);
        when(item.getQuantity()).thenReturn(1);
        when(product.getId()).thenReturn(productId);
        when(products.findForUpdate(productId)).thenReturn(Optional.of(product));
        when(product.isActive()).thenReturn(true);
        when(product.getQuantity()).thenReturn(2);
        when(product.getPrice()).thenReturn(200L);
        var reservation = mock(OrderItemRepository.ReservedQuantity.class);
        when(reservation.getProductId()).thenReturn(productId);
        when(reservation.getReservedQuantity()).thenReturn(reservedQuantity);
        when(orderItems.sumReservedByProduct(List.of(productId), OrderStatus.PENDING_PAYMENT, now))
                .thenReturn(List.of(reservation));
        var request = new PlaceOrderRequest(
                new ShippingAddress("An", "123", "Street", "Ward", "Province"), "COD", confirmedTotal);

        var error = assertThrows(ResponseStatusException.class, () -> service.place(userId, request, null));
        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        assertEquals(reason, error.getReason());
        var calls = inOrder(products, entityManager, orderItems);
        calls.verify(products).findForUpdate(productId);
        calls.verify(entityManager).refresh(product, LockModeType.PESSIMISTIC_WRITE);
        calls.verify(orderItems).sumReservedByProduct(List.of(productId), OrderStatus.PENDING_PAYMENT, now);
        verify(orders, never()).save(any());
        verify(product, never()).setQuantity(anyInt());
        verify(cartItems, never()).deleteAll(any());
    }
}
