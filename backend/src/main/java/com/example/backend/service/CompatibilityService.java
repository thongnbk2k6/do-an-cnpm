package com.example.backend.service;

import com.example.backend.entity.Product;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.stereotype.Service;

@Service
public class CompatibilityService {
    public List<CompatibilityResult> check(List<Product> products) {
        Product cpu = findByCategory(products, "CPU");
        Product mainboard = findByCategory(products, "MAINBOARD");
        Product ram = findByCategory(products, "RAM");
        List<CompatibilityResult> results = new ArrayList<>();
        compare(results, "CPU_MAINBOARD_SOCKET", cpu, mainboard, "socket", "Socket CPU và mainboard");
        compare(results, "RAM_MAINBOARD_TYPE", ram, mainboard, "ramType", "Loại RAM và mainboard");
        return List.copyOf(results);
    }

    private Product findByCategory(List<Product> products, String categoryCode) {
        return products.stream()
                .filter(product -> categoryCode.equals(product.getCategory().getCode()))
                .findFirst().orElse(null);
    }

    private void compare(List<CompatibilityResult> results, String rule, Product first,
                         Product second, String specKey, String description) {
        if (first == null || second == null) return;
        String firstValue = readSpec(first, specKey);
        String secondValue = readSpec(second, specKey);
        if (firstValue == null || secondValue == null) {
            results.add(new CompatibilityResult(rule, "UNKNOWN",
                    "Chưa đủ thông tin để kiểm tra " + description + "."));
        } else if (!firstValue.equals(secondValue)) {
            results.add(new CompatibilityResult(rule, "WARNING",
                    description + " không khớp: " + firstValue + " / " + secondValue + "."));
        } else {
            results.add(new CompatibilityResult(rule, "PASS", description + " khớp: " + firstValue + "."));
        }
    }

    private String readSpec(Product product, String key) {
        Map<String, Object> specifications = product.getSpecifications();
        if (specifications == null || specifications.get(key) == null) return null;
        String value = specifications.get(key).toString().trim();
        return value.isEmpty() ? null : value.toUpperCase(Locale.ROOT);
    }

    public record CompatibilityResult(String rule, String status, String message) {}
}
