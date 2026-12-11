package com.example.backend.service;

import com.example.backend.entity.CompatibilityRule;
import com.example.backend.entity.Product;
import com.example.backend.repository.CompatibilityRuleRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import org.springframework.stereotype.Service;

/**
 * Kiểm tra tương thích theo các CompatibilityRule đang bật trong DB.
 * Hỗ trợ ba kiểu rule trong parameters:
 *   MATCH        - spec của left bằng spec của right (không phân biệt hoa thường)
 *   AT_LEAST     - spec số của left lớn hơn hoặc bằng spec số của right
 *   POWER_BUDGET - công suất nguồn (supply) ≥ (tổng spec của consumers + baseW) × margin (FR-16);
 *                  baseW và margin nằm trong parameters nên đổi được mà không sửa code
 * Rule chỉ được xét khi build có đủ cả hai loại linh kiện. Thiếu dữ liệu trả UNKNOWN;
 * vi phạm trả về severity của rule (WARNING/ERROR/INFO); đạt trả PASS.
 */
@Service
public class CompatibilityService {
    private final CompatibilityRuleRepository rules;

    public CompatibilityService(CompatibilityRuleRepository rules) {
        this.rules = rules;
    }

    /** Rule ước tính công suất đang bật (nếu có), dùng cho AI Builder khi chọn nguồn. */
    public Optional<PowerBudget> powerBudget() {
        return rules.findByActiveTrueOrderByNameAsc().stream()
                .filter(rule -> "POWER_BUDGET".equals(String.valueOf(rule.getParameters().get("type"))))
                .map(rule -> PowerBudget.of(rule.getParameters()))
                .filter(Objects::nonNull)
                .findFirst();
    }

    public List<CompatibilityResult> check(List<Product> products) {
        List<CompatibilityResult> results = new ArrayList<>();
        for (CompatibilityRule rule : rules.findByActiveTrueOrderByNameAsc()) {
            CompatibilityResult result = evaluate(rule, products);
            if (result != null) results.add(result);
        }
        return List.copyOf(results);
    }

    /** Chạy một rule (có thể chưa lưu) trên danh sách sản phẩm; null khi rule không áp dụng (thiếu loại linh kiện). */
    public CompatibilityResult checkRule(CompatibilityRule rule, List<Product> products) {
        return evaluate(rule, products);
    }

    private CompatibilityResult evaluate(CompatibilityRule rule, List<Product> products) {
        Map<String, Object> params = rule.getParameters();
        if ("POWER_BUDGET".equals(String.valueOf(params.get("type")))) return evaluatePower(rule, products);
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

    /** Chỉ xét khi build có nguồn và ít nhất một linh kiện tiêu thụ điện được khai báo trong rule. */
    private CompatibilityResult evaluatePower(CompatibilityRule rule, List<Product> products) {
        PowerBudget budget = PowerBudget.of(rule.getParameters());
        if (budget == null) return null;
        Product psu = findByCategory(products, budget.supply().category());
        if (psu == null || !budget.hasConsumer(products)) return null;
        String label = String.valueOf(rule.getParameters().getOrDefault("label", rule.getName()));
        BigDecimal supply = readNumber(psu, budget.supply().spec());
        Long required = budget.requiredWatts(products);
        if (supply == null || required == null) return unknown(rule, label);
        String shown = "cần khoảng " + required + "W (" + budget.describe() + "), nguồn " + supply.stripTrailingZeros().toPlainString() + "W";
        if (supply.compareTo(BigDecimal.valueOf(required)) < 0) {
            return new CompatibilityResult(rule.getName(), rule.getSeverity().name(), label + " không đủ: " + shown + ".");
        }
        return new CompatibilityResult(rule.getName(), "PASS", label + " đủ: " + shown + ".");
    }

    private static CompatibilityResult unknown(CompatibilityRule rule, String label) {
        return new CompatibilityResult(rule.getName(), "UNKNOWN", "Chưa đủ thông tin để kiểm tra " + label + ".");
    }

    private static Product findByCategory(Collection<Product> products, String categoryCode) {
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

    public record Side(String category, String spec) {
        static Side of(Object raw) {
            if (!(raw instanceof Map<?, ?> map) || map.get("category") == null || map.get("spec") == null) return null;
            return new Side(map.get("category").toString(), map.get("spec").toString());
        }
    }

    /**
     * Ước tính công suất: (tổng spec của các linh kiện tiêu thụ có trong build + baseW) × margin, làm tròn lên.
     * Linh kiện tiêu thụ có mặt nhưng thiếu số liệu → null (UNKNOWN).
     */
    public record PowerBudget(List<Side> consumers, Side supply, BigDecimal baseW, BigDecimal margin) {
        static PowerBudget of(Map<String, Object> params) {
            Side supply = Side.of(params.get("supply"));
            if (supply == null || !(params.get("consumers") instanceof List<?> raw)) return null;
            List<Side> consumers = raw.stream().map(Side::of).filter(Objects::nonNull).toList();
            BigDecimal base = number(params.get("baseW"), BigDecimal.ZERO);
            BigDecimal margin = number(params.get("margin"), BigDecimal.ONE);
            if (consumers.isEmpty() || base == null || margin == null || margin.signum() <= 0) return null;
            return new PowerBudget(consumers, supply, base, margin);
        }

        public boolean hasConsumer(Collection<Product> products) {
            return consumers.stream().anyMatch(side -> findByCategory(products, side.category()) != null);
        }

        public Long requiredWatts(Collection<Product> products) {
            BigDecimal total = baseW;
            for (Side side : consumers) {
                Product part = findByCategory(products, side.category());
                if (part == null) continue;
                BigDecimal watts = readNumber(part, side.spec());
                if (watts == null) return null;
                total = total.add(watts);
            }
            return total.multiply(margin).setScale(0, RoundingMode.CEILING).longValueExact();
        }

        public BigDecimal supplyWatts(Product psu) {
            return readNumber(psu, supply.spec());
        }

        String describe() {
            String parts = String.join(" + ", consumers.stream().map(side -> side.category() + " " + side.spec()).toList());
            return "(" + parts + " + " + baseW.stripTrailingZeros().toPlainString() + "W) × "
                    + margin.stripTrailingZeros().toPlainString();
        }

        private static BigDecimal number(Object raw, BigDecimal fallback) {
            if (raw == null) return fallback;
            try {
                return new BigDecimal(raw.toString().trim());
            } catch (NumberFormatException e) {
                return null;
            }
        }
    }

    public record CompatibilityResult(String rule, String status, String message) {}
}
