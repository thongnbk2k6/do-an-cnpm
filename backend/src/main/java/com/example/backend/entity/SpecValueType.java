package com.example.backend.entity;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/** Kiểu giá trị của một SpecDefinition. product_spec_values.value luôn lưu dạng chuỗi, mã hóa/giải mã theo kiểu này. */
public enum SpecValueType {
    STRING, NUMBER, BOOLEAN, LIST;

    private static final String LIST_SEPARATOR = ",";

    public static SpecValueType infer(Object value) {
        if (value instanceof Number) return NUMBER;
        if (value instanceof Boolean) return BOOLEAN;
        if (value instanceof Collection<?>) return LIST;
        return STRING;
    }

    /** Chuyển giá trị nhận từ API thành chuỗi lưu DB. Ném IllegalArgumentException nếu sai kiểu. */
    public String encode(Object value) {
        if (value == null) throw new IllegalArgumentException("Spec value must not be null");
        return switch (this) {
            case STRING -> value.toString().trim();
            case NUMBER -> {
                BigDecimal number;
                try {
                    number = new BigDecimal(value.toString().trim());
                } catch (NumberFormatException e) {
                    throw new IllegalArgumentException("Spec value is not a number: " + value);
                }
                yield number.stripTrailingZeros().toPlainString();
            }
            case BOOLEAN -> {
                String text = value.toString().trim().toLowerCase(Locale.ROOT);
                if (!text.equals("true") && !text.equals("false")) {
                    throw new IllegalArgumentException("Spec value is not a boolean: " + value);
                }
                yield text;
            }
            case LIST -> {
                Collection<?> items = value instanceof Collection<?> c ? c : List.of(value);
                for (Object item : items) {
                    if (item == null || item.toString().contains(LIST_SEPARATOR)) {
                        throw new IllegalArgumentException("List items must not be null or contain a comma");
                    }
                }
                yield items.stream().map(item -> item.toString().trim()).collect(Collectors.joining(LIST_SEPARATOR));
            }
        };
    }

    /** Chuyển chuỗi lưu DB thành giá trị trả về API: Long/Double, Boolean, List of String hoặc String. */
    public Object decode(String stored) {
        if (stored == null) return null;
        return switch (this) {
            case STRING -> stored;
            case NUMBER -> {
                try {
                    BigDecimal number = new BigDecimal(stored);
                    if (number.scale() <= 0) yield number.longValueExact();
                    yield number.doubleValue();
                } catch (NumberFormatException | ArithmeticException e) {
                    yield stored;
                }
            }
            case BOOLEAN -> Boolean.parseBoolean(stored);
            case LIST -> stored.isEmpty() ? List.of()
                    : Arrays.stream(stored.split(LIST_SEPARATOR)).map(String::trim).toList();
        };
    }
}
