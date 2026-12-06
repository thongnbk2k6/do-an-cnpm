package com.example.backend.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.example.backend.entity.Cart;
import com.example.backend.entity.CartItem;
import com.example.backend.entity.Customer;
import com.example.backend.entity.OrderStatus;
import com.example.backend.entity.Product;
import com.example.backend.repository.CartItemRepository;
import com.example.backend.repository.CartRepository;
import com.example.backend.repository.CustomerRepository;
import com.example.backend.repository.OrderItemRepository;
import com.example.backend.repository.ProductRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

class CartServiceTest {
    @Test
    void readsAndValidatesCartAgainstAvailableStock() {
        CustomerRepository customers = mock(CustomerRepository.class);
        CartRepository carts = mock(CartRepository.class);
        CartItemRepository items = mock(CartItemRepository.class);
        ProductRepository products = mock(ProductRepository.class);
        OrderItemRepository orderItems = mock(OrderItemRepository.class);
        Instant now = Instant.parse("2026-11-20T08:00:00Z");
        CartService service = new CartService(customers, carts, items, products,
                new InventoryService(orderItems), new PricingService(mock(com.example.backend.repository.FlashSaleItemRepository.class)), Clock.fixed(now, ZoneOffset.UTC));

        UUID userId = UUID.randomUUID();
        UUID cartId = UUID.randomUUID();
        UUID productId = UUID.randomUUID();
        Cart cart = mock(Cart.class);
        Customer cartOwner = mock(Customer.class);
        when(cartOwner.getId()).thenReturn(userId);
        when(cart.getCustomer()).thenReturn(cartOwner);
        CartItem item = mock(CartItem.class);
        Product product = mock(Product.class);
        when(customers.findForUpdate(userId)).thenReturn(Optional.of(mock(Customer.class)));
        when(carts.findByCustomerId(userId)).thenReturn(Optional.of(cart));
        when(cart.getId()).thenReturn(cartId);
        when(items.findByCartId(cartId)).thenReturn(List.of(item));
        when(items.findByCartIdAndProductId(cartId, productId)).thenReturn(Optional.of(item));
        when(item.getProduct()).thenReturn(product);
        when(item.getQuantity()).thenReturn(3);
        when(products.findByIdAndActiveTrue(productId)).thenReturn(Optional.of(product));
        when(product.getId()).thenReturn(productId);
        when(product.isActive()).thenReturn(true);
        when(product.getQuantity()).thenReturn(5);
        var reservation = mock(OrderItemRepository.ReservedQuantity.class);
        when(reservation.getProductId()).thenReturn(productId);
        when(reservation.getReservedQuantity()).thenReturn(3L);
        when(orderItems.sumReservedByProduct(List.of(productId), OrderStatus.PENDING_PAYMENT, now))
                .thenReturn(List.of(reservation));

        var line = service.get(userId).items().getFirst();
        assertEquals(2, line.availableQuantity());
        assertFalse(line.available());
        assertEquals(HttpStatus.CONFLICT,
                assertThrows(ResponseStatusException.class, () -> service.add(userId, productId, 1)).getStatusCode());
        assertEquals(HttpStatus.CONFLICT,
                assertThrows(ResponseStatusException.class, () -> service.update(userId, productId, 3)).getStatusCode());
        verify(item, never()).setQuantity(anyInt());
    }
}
