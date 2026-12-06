package com.example.backend.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.example.backend.entity.Category;
import com.example.backend.entity.Combo;
import com.example.backend.entity.ComboItem;
import com.example.backend.entity.Product;
import com.example.backend.repository.ComboItemRepository;
import com.example.backend.repository.ComboRepository;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

class ComboServiceTest {
    @Test
    void rejectsIncompatibleComboBeforeAddingToCart() {
        ComboRepository combos = mock(ComboRepository.class);
        ComboItemRepository items = mock(ComboItemRepository.class);
        CartService cart = mock(CartService.class);
        ComboService service = new ComboService(combos, items, TestCompatibilityRules.service(), cart, new PricingService(mock(com.example.backend.repository.FlashSaleItemRepository.class)));
        Combo combo = new Combo("Gaming", null, "GAMING");
        Product cpu = product("CPU", Map.of("socket", "AM5"));
        Product board = product("MAINBOARD", Map.of("socket", "LGA1700"));
        when(combos.findByIdAndActiveTrue(combo.getId())).thenReturn(Optional.of(combo));
        when(items.findByComboId(combo.getId())).thenReturn(List.of(
                new ComboItem(combo, cpu, 1), new ComboItem(combo, board, 1)));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.addToCart(UUID.randomUUID(), combo.getId()));

        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        verifyNoInteractions(cart);
    }

    @Test
    void calculatesTotalAndReportsUnavailableProduct() {
        ComboRepository combos = mock(ComboRepository.class);
        ComboItemRepository items = mock(ComboItemRepository.class);
        ComboService service = new ComboService(combos, items, TestCompatibilityRules.service(), mock(CartService.class), new PricingService(mock(com.example.backend.repository.FlashSaleItemRepository.class)));
        Combo combo = new Combo("Study", null, "STUDY");
        Product cpu = product("CPU", Map.of());
        when(combos.findByIdAndActiveTrue(combo.getId())).thenReturn(Optional.of(combo));
        when(items.findByComboId(combo.getId())).thenReturn(List.of(new ComboItem(combo, cpu, 2)));

        ComboService.ComboResponse response = service.get(combo.getId());

        assertEquals(200, response.total());
        assertFalse(response.available());
    }

    private static Product product(String category, Map<String, Object> specs) {
        return new Product(UUID.randomUUID(), UUID.randomUUID().toString(), category, "Brand", null,
                100, 1, null, new Category(UUID.randomUUID(), category, category), specs);
    }
}
