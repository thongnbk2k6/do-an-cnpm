package com.example.backend.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import com.example.backend.dto.admin.InventoryAdjustmentRequest;
import com.example.backend.entity.OrderStatus;
import com.example.backend.entity.Product;
import com.example.backend.entity.Staff;
import com.example.backend.repository.*;
import jakarta.persistence.EntityManager;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

class AdminServiceTest {
    @Test
    void rejectsStockAdjustmentThatWouldGoBelowZero() {
        assertAdjustmentRejected(-3, HttpStatus.BAD_REQUEST);
    }

    @Test
    void rejectsStockAdjustmentBelowReservedQuantity() {
        assertAdjustmentRejected(-1, HttpStatus.CONFLICT);
    }

    private void assertAdjustmentRejected(int change, HttpStatus expectedStatus) {
        ProductRepository products = mock(ProductRepository.class);
        UserRepository users = mock(UserRepository.class);
        StaffRepository staff = mock(StaffRepository.class);
        InventoryAdjustmentRepository history = mock(InventoryAdjustmentRepository.class);
        CustomerOrderRepository orders = mock(CustomerOrderRepository.class);
        PasswordEncoder passwords = mock(PasswordEncoder.class);
        EntityManager em = mock(EntityManager.class);
        OrderItemRepository orderItems = mock(OrderItemRepository.class);
        Instant now = Instant.parse("2026-11-20T08:00:00Z");
        AdminService service = new AdminService(products, users, staff, mock(CustomerRepository.class),
                history, orders, passwords, em,
                new InventoryService(orderItems), Clock.fixed(now, ZoneOffset.UTC),
                mock(org.springframework.context.ApplicationEventPublisher.class), mock(AuditService.class));
        UUID staffId = UUID.randomUUID(), productId = UUID.randomUUID();
        Product product = mock(Product.class);
        when(staff.findById(staffId)).thenReturn(Optional.of(mock(Staff.class)));
        when(products.findForUpdate(productId)).thenReturn(Optional.of(product));
        when(product.getQuantity()).thenReturn(2);
        var reservation = mock(OrderItemRepository.ReservedQuantity.class);
        when(reservation.getProductId()).thenReturn(productId);
        when(reservation.getReservedQuantity()).thenReturn(2L);
        when(orderItems.sumReservedByProduct(List.of(productId), OrderStatus.PENDING_PAYMENT, now))
                .thenReturn(List.of(reservation));

        var error = assertThrows(ResponseStatusException.class,
                () -> service.adjust(staffId, productId, new InventoryAdjustmentRequest(change, "Correction")));
        assertEquals(expectedStatus, error.getStatusCode());
        verify(product, never()).setQuantity(anyInt());
        verify(history, never()).save(any());
    }
}
