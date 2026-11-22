package com.example.backend.service;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import com.example.backend.dto.admin.InventoryAdjustmentRequest;
import com.example.backend.entity.Product;
import com.example.backend.entity.Staff;
import com.example.backend.repository.*;
import jakarta.persistence.EntityManager;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

class AdminServiceTest {
    @Test
    void rejectsStockAdjustmentThatWouldGoBelowZero() {
        ProductRepository products = mock(ProductRepository.class);
        UserRepository users = mock(UserRepository.class);
        StaffRepository staff = mock(StaffRepository.class);
        InventoryAdjustmentRepository history = mock(InventoryAdjustmentRepository.class);
        CustomerOrderRepository orders = mock(CustomerOrderRepository.class);
        PasswordEncoder passwords = mock(PasswordEncoder.class);
        EntityManager em = mock(EntityManager.class);
        AdminService service = new AdminService(products, users, staff, mock(CustomerRepository.class), history, orders, passwords, em);
        UUID staffId = UUID.randomUUID(), productId = UUID.randomUUID();
        Product product = mock(Product.class);
        when(staff.findById(staffId)).thenReturn(Optional.of(mock(Staff.class)));
        when(products.findForUpdate(productId)).thenReturn(Optional.of(product));
        when(product.getQuantity()).thenReturn(2);

        assertThrows(ResponseStatusException.class,
                () -> service.adjust(staffId, productId, new InventoryAdjustmentRequest(-3, "Correction")));
        verify(product, never()).setQuantity(anyInt());
        verify(history, never()).save(any());
    }
}
