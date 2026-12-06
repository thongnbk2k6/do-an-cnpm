package com.example.backend.dto.build;

import com.example.backend.service.PCBuildService;
import com.example.backend.dto.product.FlashSaleInfo;
import java.util.List;
import java.util.UUID;

public record BuildResponse(UUID buildId, String name, Long targetBudget, long total,
                            List<Item> items, List<Compatibility> compatibility) {
    public record Item(UUID productId, String category, String name, long price,
                       int quantity, boolean active, int availableQuantity, long originalPrice, FlashSaleInfo flashSale) {}

    public record Compatibility(String rule, String status, String message) {}

    public static BuildResponse from(PCBuildService.BuildResponse source) {
        List<Item> items = source.items().stream()
                .map(item -> new Item(item.productId(), item.category(), item.name(), item.price(),
                        item.quantity(), item.active(), item.availableQuantity(), item.originalPrice(), item.flashSale()))
                .toList();
        List<Compatibility> compatibility = source.compatibility().stream()
                .map(result -> new Compatibility(result.rule(), result.status(), result.message()))
                .toList();
        return new BuildResponse(source.buildId(), source.name(), source.targetBudget(), source.total(),
                items, compatibility);
    }
}
