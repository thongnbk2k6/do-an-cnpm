package com.example.backend.service;

import com.example.backend.dto.cart.CartResponse;
import com.example.backend.entity.Combo;
import com.example.backend.entity.ComboItem;
import com.example.backend.entity.Product;
import com.example.backend.repository.ComboItemRepository;
import com.example.backend.repository.ComboRepository;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ComboService {
    private final ComboRepository combos;
    private final ComboItemRepository comboItems;
    private final CompatibilityService compatibilityService;
    private final CartService cartService;

    public ComboService(ComboRepository combos, ComboItemRepository comboItems,
                        CompatibilityService compatibilityService, CartService cartService) {
        this.combos = combos;
        this.comboItems = comboItems;
        this.compatibilityService = compatibilityService;
        this.cartService = cartService;
    }

    @Transactional(readOnly = true)
    public List<ComboResponse> list(String useCase) {
        List<Combo> result = useCase == null || useCase.isBlank()
                ? combos.findByActiveTrue()
                : combos.findByUseCaseIgnoreCaseAndActiveTrue(useCase.trim());
        return result.stream()
                .map(combo -> toResponse(combo, comboItems.findByComboId(combo.getId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public ComboResponse get(UUID comboId) {
        Combo combo = findActiveCombo(comboId);
        return toResponse(combo, comboItems.findByComboId(comboId));
    }

    @Transactional
    public CartResponse addToCart(UUID userId, UUID comboId) {
        Combo combo = findActiveCombo(comboId);
        List<ComboItem> items = comboItems.findByComboId(combo.getId()).stream()
                .sorted(Comparator.comparing(item -> item.getProduct().getId()))
                .toList();
        if (items.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Combo has no products");
        }
        List<Product> products = items.stream().map(ComboItem::getProduct).toList();
        boolean hasUnresolvedIssue = compatibilityService.check(products).stream()
                .anyMatch(result -> "WARNING".equals(result.status()) || "UNKNOWN".equals(result.status()));
        if (hasUnresolvedIssue) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Combo has unresolved compatibility issues");
        }
        CartResponse result = null;
        for (ComboItem item : items) {
            result = cartService.add(userId, item.getProduct().getId(), item.getQuantity());
        }
        return result;
    }

    private Combo findActiveCombo(UUID comboId) {
        return combos.findByIdAndActiveTrue(comboId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Combo not found"));
    }

    private ComboResponse toResponse(Combo combo, List<ComboItem> items) {
        List<ComboItemResponse> itemResponses = items.stream().map(item -> {
            Product product = item.getProduct();
            return new ComboItemResponse(product.getId(), product.getCategory().getCode(), product.getName(),
                    product.getPrice(), item.getQuantity(), product.isActive(), product.getQuantity());
        }).toList();
        long total = 0;
        try {
            for (ComboItem item : items) {
                long subtotal = Math.multiplyExact(item.getProduct().getPrice(), (long) item.getQuantity());
                total = Math.addExact(total, subtotal);
            }
        } catch (ArithmeticException exception) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Combo total is too large");
        }
        boolean available = !items.isEmpty() && items.stream().allMatch(item ->
                item.getProduct().isActive() && item.getProduct().getQuantity() >= item.getQuantity());
        return new ComboResponse(combo.getId(), combo.getName(), combo.getDescription(), combo.getUseCase(),
                total, available, itemResponses);
    }

    public record ComboItemResponse(UUID productId, String category, String name, long price,
                                    int quantity, boolean active, int availableQuantity) {}
    public record ComboResponse(UUID comboId, String name, String description, String useCase, long total,
                                boolean available, List<ComboItemResponse> items) {}
}
