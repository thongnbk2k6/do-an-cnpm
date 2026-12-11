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
        // FR-19: cảnh báo tương thích không chặn; chỉ chặn khi có sản phẩm ngừng bán hoặc không đủ hàng,
        // và nêu tên sản phẩm đó (UC-01 E1). Kiểm tra hết trước khi thêm món nào.
        for (ComboItem item : items) {
            Product product = item.getProduct();
            if (!product.isActive()) throw unavailable(product.getName() + " đã ngừng bán");
            if (product.getQuantity() < item.getQuantity()) {
                throw unavailable(product.getName() + " chỉ còn " + Math.max(product.getQuantity(), 0) + " sản phẩm");
            }
        }
        // Cả combo nằm trong một transaction: món nào lỗi (vd hàng đang được giữ cho đơn chờ thanh toán,
        // hoặc giỏ đã có sẵn món đó) thì không món nào được thêm.
        CartResponse result = null;
        for (ComboItem item : items) {
            try {
                result = cartService.add(userId, item.getProduct().getId(), item.getQuantity());
            } catch (ResponseStatusException ex) {
                if (ex.getStatusCode() == HttpStatus.NOT_FOUND) throw unavailable(item.getProduct().getName() + " đã ngừng bán");
                if (ex.getStatusCode() == HttpStatus.CONFLICT) {
                    throw unavailable(item.getProduct().getName() + " không còn đủ hàng cho combo");
                }
                throw ex;
            }
        }
        return result;
    }

    private static ResponseStatusException unavailable(String reason) {
        return new ResponseStatusException(HttpStatus.CONFLICT, reason + ". Combo chưa được thêm vào giỏ.");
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
        // Kết quả tương thích chỉ để hiển thị (FR-13); không chặn thêm vào giỏ.
        var compatibility = compatibilityService.check(items.stream().map(ComboItem::getProduct).toList());
        return new ComboResponse(combo.getId(), combo.getName(), combo.getDescription(), combo.getUseCase(),
                total, available, itemResponses, compatibility);
    }

    public record ComboItemResponse(UUID productId, String category, String name, long price,
                                    int quantity, boolean active, int availableQuantity, long originalPrice, FlashSaleInfo flashSale) {}
    public record ComboResponse(UUID comboId, String name, String description, String useCase, long total,
                                boolean available, List<ComboItemResponse> items,
                                List<CompatibilityService.CompatibilityResult> compatibility) {}
}
