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
        Product gpu = findByCategory(products, "GPU");
        Product psu = findByCategory(products, "PSU");
        List<CompatibilityResult> results = new ArrayList<>();
        compare(results, "CPU_MAINBOARD_SOCKET", cpu, mainboard, "socket", "Socket CPU và mainboard");
        compare(results, "RAM_MAINBOARD_TYPE", ram, mainboard, "ramType", "Loại RAM và mainboard");
        checkPsuWattage(results, gpu, psu);
        return List.copyOf(results);
    }

    /** Công suất nguồn phải đạt mức khuyến nghị của GPU. */
    private void checkPsuWattage(List<CompatibilityResult> results, Product gpu, Product psu) {
        if (gpu == null || psu == null) return;
        Integer required = readInt(gpu, "recommendedPsuW");
        Integer actual = readInt(psu, "wattage");
        if (required == null || actual == null) {
            results.add(new CompatibilityResult("PSU_WATTAGE", "UNKNOWN",
                    "Chưa đủ thông tin để kiểm tra công suất nguồn."));
        } else if (actual < required) {
            results.add(new CompatibilityResult("PSU_WATTAGE", "WARNING",
                    "Nguồn " + actual + "W thấp hơn mức khuyến nghị " + required + "W của GPU."));
        } else {
            results.add(new CompatibilityResult("PSU_WATTAGE", "PASS",
                    "Nguồn " + actual + "W đủ cho GPU (khuyến nghị " + required + "W)."));
        }
    }

    private Integer readInt(Product product, String key) {
        Map<String, Object> specifications = product.getSpecifications();
        if (specifications == null) return null;
        Object value = specifications.get(key);
        if (value instanceof Number number) return number.intValue();
        if (value == null) return null;
        try {
            return Integer.parseInt(value.toString().trim());
        } catch (NumberFormatException e) {
            return null;
        }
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
