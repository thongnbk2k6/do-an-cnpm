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
    private final ComboRepository combos = mock(ComboRepository.class);
    private final ComboItemRepository items = mock(ComboItemRepository.class);
    private final CartService cart = mock(CartService.class);
    private final ComboService service = new ComboService(combos, items, TestCompatibilityRules.service(), cart,
            new PricingService(mock(com.example.backend.repository.FlashSaleItemRepository.class)));

    private Combo combo(Product... parts) {
        Combo combo = new Combo("Gaming", null, "GAMING");
        when(combos.findByIdAndActiveTrue(combo.getId())).thenReturn(Optional.of(combo));
        when(items.findByComboId(combo.getId())).thenReturn(
                java.util.Arrays.stream(parts).map(p -> new ComboItem(combo, p, 1)).toList());
        return combo;
    }

    @Test
    void comboWithCompatibilityWarningIsStillAddedToCartAndShowsWarning() {
        // FR-19: cảnh báo tương thích không chặn thêm vào giỏ.
        Product cpu = product("CPU", Map.of("socket", "AM5"));
        Product board = product("MAINBOARD", Map.of("socket", "LGA1700"));
        Combo combo = combo(cpu, board);
        UUID userId = UUID.randomUUID();

        service.addToCart(userId, combo.getId());

        verify(cart).add(userId, cpu.getId(), 1);
        verify(cart).add(userId, board.getId(), 1);
        var compatibility = service.get(combo.getId()).compatibility();
        assertTrue(compatibility.stream().anyMatch(r -> r.rule().equals("CPU_MAINBOARD_SOCKET") && r.status().equals("WARNING")));
    }

    @Test
    void inactiveOrOutOfStockProductBlocksWholeComboAndIsNamed() {
        Product cpu = product("CPU", Map.of("socket", "AM5"));
        Product gpu = product("GPU", Map.of());
        gpu.setName("RTX 4060");
        gpu.setActive(false);
        Combo inactive = combo(cpu, gpu);

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.addToCart(UUID.randomUUID(), inactive.getId()));
        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        assertTrue(error.getReason().contains("RTX 4060 đã ngừng bán"));
        verifyNoInteractions(cart);

        gpu.setActive(true);
        gpu.setQuantity(0);
        Combo soldOut = combo(cpu, gpu);
        error = assertThrows(ResponseStatusException.class, () -> service.addToCart(UUID.randomUUID(), soldOut.getId()));
        assertTrue(error.getReason().contains("RTX 4060 chỉ còn 0 sản phẩm"));
        verifyNoInteractions(cart);
    }

    @Test
    void stockHeldByOtherOrdersIsReportedWithProductName() {
        Product cpu = product("CPU", Map.of());
        cpu.setName("Ryzen 5 7600");
        Combo combo = combo(cpu);
        UUID userId = UUID.randomUUID();
        when(cart.add(userId, cpu.getId(), 1)).thenThrow(CartService.conflict("Insufficient stock"));

        ResponseStatusException error = assertThrows(ResponseStatusException.class, () -> service.addToCart(userId, combo.getId()));
        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        assertTrue(error.getReason().contains("Ryzen 5 7600 không còn đủ hàng"));
    }

    @Test
    void calculatesTotalAndReportsUnavailableProduct() {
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
