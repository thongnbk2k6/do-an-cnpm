package com.example.backend.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import com.example.backend.dto.order.*;
import com.example.backend.entity.*;
import com.example.backend.repository.*;
import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

class OrderServiceTest {
    @Test
    void rejectsChangedTotalBeforeCreatingOrderOrReducingStock() {
        CartService carts = mock(CartService.class);
        CartItemRepository cartItems = mock(CartItemRepository.class);
        ProductRepository products = mock(ProductRepository.class);
        CustomerOrderRepository orders = mock(CustomerOrderRepository.class);
        OrderItemRepository orderItems = mock(OrderItemRepository.class);
        EntityManager entityManager = mock(EntityManager.class);
        OrderService service = new OrderService(carts, cartItems, mock(CustomerRepository.class), mock(StaffRepository.class), products, orders,
                orderItems, mock(PaymentRepository.class), mock(OrderStatusHistoryRepository.class), entityManager);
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
        var request = new PlaceOrderRequest(new ShippingAddress("An", "123", "Street", "Ward", "Province"), "COD", 100L);

        assertThrows(ResponseStatusException.class, () -> service.place(userId, request));
        verify(orders, never()).save(any());
        verify(product, never()).setQuantity(anyInt());
        verify(cartItems, never()).deleteAll(any(Iterable.class));
    }
}
