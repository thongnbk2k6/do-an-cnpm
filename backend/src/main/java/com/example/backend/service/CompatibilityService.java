package com.example.backend.service;

import com.example.backend.entity.CompatibilityRule;
import com.example.backend.entity.Product;
import com.example.backend.repository.CompatibilityRuleRepository;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.stereotype.Service;

/**
 * Kiểm tra tương thích theo các CompatibilityRule đang bật trong DB.
 * Hỗ trợ hai kiểu rule trong parameters:
 *   MATCH    - spec của left bằng spec của right (không phân biệt hoa thường)
 *   AT_LEAST - spec số của left lớn hơn hoặc bằng spec số của right
 * Rule chỉ được xét khi build có đủ cả hai loại linh kiện. Thiếu dữ liệu trả UNKNOWN;
 * vi phạm trả về severity của rule (WARNING/ERROR/INFO); đạt trả PASS.
 */
@Service
public class CompatibilityService {
    private final CompatibilityRuleRepository rules;

    public CompatibilityService(CompatibilityRuleRepository rules) {
        this.rules = rules;
    }

    public List<CompatibilityResult> check(List<Product> products) {
        List<CompatibilityResult> results = new ArrayList<>();
        for (CompatibilityRule rule : rules.findByActiveTrueOrderByNameAsc()) {
            CompatibilityResult result = evaluate(rule, products);
            if (result != null) results.add(result);
        }
        return List.copyOf(results);
    }

    private CompatibilityResult evaluate(CompatibilityRule rule, List<Product> products) {
        Map<String, Object> params = rule.getParameters();
        Side left = Side.of(params.get("left"));
        Side right = Side.of(params.get("right"));
        if (left == null || right == null) return null;
        Product first = findByCategory(products, left.category());
        Product second = findByCategory(products, right.category());
        if (first == null || second == null) return null;

        String label = String.valueOf(params.getOrDefault("label", rule.getName()));
        String unit = params.get("unit") == null ? "" : params.get("unit").toString();
        String failure = rule.getSeverity().name();
        String type = String.valueOf(params.get("type"));
        return switch (type) {
            case "MATCH" -> {
                String a = readText(first, left.spec());
                String b = readText(second, right.spec());
                if (a == null || b == null) yield unknown(rule, label);
                if (!a.equals(b)) yield new CompatibilityResult(rule.getName(), failure, label + " không khớp: " + a + " / " + b + ".");
                yield new CompatibilityResult(rule.getName(), "PASS", label + " khớp: " + a + ".");
            }
            case "AT_LEAST" -> {
                BigDecimal a = readNumber(first, left.spec());
                BigDecimal b = readNumber(second, right.spec());
                if (a == null || b == null) yield unknown(rule, label);
                String shownA = a.stripTrailingZeros().toPlainString() + unit;
                String shownB = b.stripTrailingZeros().toPlainString() + unit;
                if (a.compareTo(b) < 0) yield new CompatibilityResult(rule.getName(), failure, label + " không đạt: " + shownA + " < " + shownB + ".");
                yield new CompatibilityResult(rule.getName(), "PASS", label + " đạt: " + shownA + " ≥ " + shownB + ".");
            }
            default -> null;
        };
    }

    private static CompatibilityResult unknown(CompatibilityRule rule, String label) {
        return new CompatibilityResult(rule.getName(), "UNKNOWN", "Chưa đủ thông tin để kiểm tra " + label + ".");
    }

    private static Product findByCategory(List<Product> products, String categoryCode) {
        return products.stream()
                .filter(product -> categoryCode.equalsIgnoreCase(product.getCategory().getCode()))
                .findFirst().orElse(null);
    }

    private static String readText(Product product, String key) {
        Object value = product.getSpecifications().get(key);
        if (value == null) return null;
        String text = value.toString().trim();
        return text.isEmpty() ? null : text.toUpperCase(Locale.ROOT);
    }

    private static BigDecimal readNumber(Product product, String key) {
        Object value = product.getSpecifications().get(key);
        if (value == null) return null;
        try {
            return new BigDecimal(value.toString().trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private record Side(String category, String spec) {
        static Side of(Object raw) {
            if (!(raw instanceof Map<?, ?> map) || map.get("category") == null || map.get("spec") == null) return null;
            return new Side(map.get("category").toString(), map.get("spec").toString());
        }
    }

    public record CompatibilityResult(String rule, String status, String message) {}
}
