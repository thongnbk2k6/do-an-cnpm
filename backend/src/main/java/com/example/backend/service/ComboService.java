package com.example.backend.service;

import com.example.backend.dto.cart.CartResponse;
import com.example.backend.entity.Combo;
import com.example.backend.entity.ComboItem;
import com.example.backend.entity.Product;
import com.example.backend.dto.product.FlashSaleInfo;
import java.time.Instant;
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
    private final PricingService pricing;

    public ComboService(ComboRepository combos, ComboItemRepository comboItems,
                        CompatibilityService compatibilityService, CartService cartService, PricingService pricing) {
        this.combos = combos;
        this.comboItems = comboItems;
        this.compatibilityService = compatibilityService;
        this.cartService = cartService;
        this.pricing = pricing;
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
                .anyMatch(result -> !"PASS".equals(result.status()) && !"INFO".equals(result.status()));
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
        var quotes = pricing.quote(items.stream()
                .map(item -> new PricingService.Line(item.getProduct(), item.getQuantity())).toList(), null, Instant.now());
        List<ComboItemResponse> itemResponses = new java.util.ArrayList<>();
        long total = 0;
        try {
            for (int index = 0; index < items.size(); index++) {
                ComboItem item = items.get(index);
                Product product = item.getProduct();
                var quote = quotes.get(index);
                itemResponses.add(new ComboItemResponse(product.getId(), product.getCategory().getCode(),
                        product.getName(), quote.unitPrice(), item.getQuantity(), product.isActive(),
                        product.getQuantity(), product.getPrice(), quote.flashSale()));
                total = Math.addExact(total, Math.multiplyExact(quote.unitPrice(), (long) item.getQuantity()));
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
                                    int quantity, boolean active, int availableQuantity, long originalPrice, FlashSaleInfo flashSale) {}
    public record ComboResponse(UUID comboId, String name, String description, String useCase, long total,
                                boolean available, List<ComboItemResponse> items) {}
}
