package vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.regex.Pattern;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.error.DomainException;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.error.FieldIssue;

/**
 * Tập tham số cấu hình của một rule tương thích.
 */
public final class RuleParameters {

    private static final Pattern SNAKE_CASE_PATTERN = Pattern.compile("^[a-z][a-z0-9_]{0,63}$");
    public static final long MAX_VALUE = 100_000L;
    public static final int MAX_KEYS = 16;

    private final Map<String, Long> values;

    private RuleParameters(Map<String, Long> values) {
        this.values = Collections.unmodifiableMap(new TreeMap<>(values));
    }

    public static RuleParameters defaults(RuleTypeDescriptor descriptor) {
        Objects.requireNonNull(descriptor, "descriptor");
        Map<String, Long> defaults = new TreeMap<>();
        for (ParameterSpec spec : descriptor.parameterSpecs()) {
            defaults.put(spec.key(), spec.defaultValue());
        }
        return new RuleParameters(defaults);
    }

    public static RuleParameters of(Map<String, ?> raw) {
        if (raw == null || raw.isEmpty()) {
            return new RuleParameters(Map.of());
        }
        Map<String, Long> map = new TreeMap<>();
        raw.forEach((key, val) -> {
            if (key != null && val instanceof Number number) {
                map.put(key, number.longValue());
            }
        });
        return new RuleParameters(map);
    }

    public static Map<String, Long> validate(Map<String, Long> raw) {
        if (raw == null) {
            return Map.of();
        }
        if (raw.size() > MAX_KEYS) {
            throw new DomainException(RuleErrorCode.RULE_PARAMETERS_INVALID,
                    "Tối đa " + MAX_KEYS + " tham số được phép cấu hình",
                    Map.of("maxKeys", MAX_KEYS));
        }
        List<FieldIssue> issues = new ArrayList<>();
        for (Map.Entry<String, Long> entry : raw.entrySet()) {
            String key = entry.getKey();
            Long value = entry.getValue();
            if (key == null || !SNAKE_CASE_PATTERN.matcher(key).matches()) {
                issues.add(new FieldIssue("parameters", "Tên tham số phải theo dạng snake_case: " + key));
                continue;
            }
            if (value == null || value < 0 || value > MAX_VALUE) {
                issues.add(new FieldIssue("parameters." + key, "Giá trị phải nằm trong khoảng từ 0 đến " + MAX_VALUE));
            }
        }
        if (!issues.isEmpty()) {
            throw new DomainException(RuleErrorCode.RULE_PARAMETERS_INVALID, "Tham số quy tắc không hợp lệ.",
                    Map.of(), issues);
        }
        return Map.copyOf(raw);
    }

    public static RuleParameters validate(RuleTypeDescriptor descriptor, Map<String, Object> raw) {
        Objects.requireNonNull(descriptor, "descriptor");
        Objects.requireNonNull(raw, "raw");

        Map<String, Long> merged = new TreeMap<>();
        for (ParameterSpec spec : descriptor.parameterSpecs()) {
            merged.put(spec.key(), spec.defaultValue());
        }
        raw.forEach((key, value) -> {
            ParameterSpec spec = descriptor.parameter(key)
                    .orElseGet(() -> findByNormalizedKey(descriptor, key)
                            .orElseThrow(() -> invalid(descriptor.ruleCode(), key, "không được hỗ trợ")));
            merged.put(spec.key(), toBoundedLong(descriptor.ruleCode(), spec, value));
        });

        return new RuleParameters(merged);
    }

    private static java.util.Optional<ParameterSpec> findByNormalizedKey(RuleTypeDescriptor descriptor, String key) {
        String normalized = normalize(key);
        for (ParameterSpec spec : descriptor.parameterSpecs()) {
            if (normalize(spec.key()).equals(normalized)) {
                return java.util.Optional.of(spec);
            }
        }
        return java.util.Optional.empty();
    }

    private static String normalize(String s) {
        return s.replace("_", "").toLowerCase(Locale.ROOT);
    }

    public long get(String specKey) {
        return getOrDefault(specKey, 0L);
    }

    public long getOrDefault(String specKey, long defaultValue) {
        Long val = values.get(specKey);
        if (val != null) {
            return val;
        }
        String normalized = normalize(specKey);
        for (Map.Entry<String, Long> entry : values.entrySet()) {
            if (normalize(entry.getKey()).equals(normalized)) {
                return entry.getValue();
            }
        }
        return defaultValue;
    }

    public Map<String, Long> asMap() {
        return values;
    }

    private static long toBoundedLong(String ruleCode, ParameterSpec spec, Object value) {
        if (!(value instanceof Integer || value instanceof Long)) {
            throw invalid(ruleCode, spec.key(), "phải là số nguyên");
        }
        long number = ((Number) value).longValue();
        if (number < spec.min() || number > spec.max()) {
            throw invalid(ruleCode, spec.key(), "phải nằm trong khoảng " + spec.min() + ".." + spec.max());
        }
        return number;
    }

    private static DomainException invalid(String ruleCode, String key, String reason) {
        return new DomainException(
                RuleErrorCode.RULE_PARAMETERS_INVALID,
                "Tham số " + key + " của quy tắc " + ruleCode + " " + reason,
                Map.of("ruleCode", ruleCode, "parameter", key),
                List.of(new FieldIssue("parameters." + key, reason)));
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof RuleParameters other && values.equals(other.values);
    }

    @Override
    public int hashCode() {
        return values.hashCode();
    }
}
