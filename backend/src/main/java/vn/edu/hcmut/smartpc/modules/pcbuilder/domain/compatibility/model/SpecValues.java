package vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalLong;

public final class SpecValues {
    
    private final Map<String, String> values;

    private SpecValues(Map<String, String> values) {
        this.values = Collections.unmodifiableMap(new LinkedHashMap<>(values));
    }

    public static SpecValues of(Map<String, String> raw) {
        Objects.requireNonNull(raw, "raw");

        Map<String, String> normalized = new LinkedHashMap<>();
        raw.forEach((rawKey, rawValue) -> {
            if (rawKey == null || rawValue == null) return;
            String key = normalizeKey(rawKey);
            String value = rawValue.strip();
            if (value.isEmpty()) return;
            String previous = normalized.putIfAbsent(key, value);
            if (previous != null && !previous.equals(value)) {
                throw new IllegalArgumentException("Conficting values for specification key " + key);
            }
        });

        return new SpecValues(normalized);
    }

    public Optional<String> text(String key) {
        return Optional.ofNullable(values.get(normalizeKey(key)))
                .filter(value -> !value.isBlank())
                .map(value -> value.toUpperCase(Locale.ROOT));
    }

    public OptionalLong number(String key) {
        String value = values.get(normalizeKey(key));
        if (value == null) return OptionalLong.empty();
        try {
            return OptionalLong.of(Long.parseLong(value));
        } catch (NumberFormatException ex) {
            return OptionalLong.empty();
        }
    }

    public Optional<Boolean> bool(String key) {
        String value = values.get(normalizeKey(key));
        if (value == null) return Optional.empty();
        return switch (value.toLowerCase(Locale.ROOT)) {
            case "true" -> Optional.of(Boolean.TRUE);
            case "false" -> Optional.of(Boolean.FALSE);
            default -> Optional.empty();
        };
    }

    public List<String> list(String key) {
        return Optional.ofNullable(values.get(normalizeKey(key)))
                .map(value -> Arrays.stream(value.split(","))
                        .map(v -> v.strip().toUpperCase(Locale.ROOT))
                        .filter(v -> !v.isEmpty())
                        .toList())
                .orElse(List.of());
    }

    public Map<String, String> asMap() {
        return values;
    }

    private static String normalizeKey(String key) {
        Objects.requireNonNull(key, "key");
        String normalized = key.strip();
        if (normalized.isEmpty()) {
            throw new IllegalArgumentException("Specification key must not be blank");
        }
        return normalized.toLowerCase(Locale.ROOT);
    }
}
