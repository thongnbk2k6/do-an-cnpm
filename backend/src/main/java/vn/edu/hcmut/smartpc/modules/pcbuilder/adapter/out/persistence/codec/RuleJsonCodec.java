package vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.out.persistence.codec;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Component;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.BuildSnapshot;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.ComponentView;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.FindingKind;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.ProductCategory;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.Severity;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.ExpectedFinding;

/**
 * Bộ chuyển đổi JSONB cho test case payload và expected findings.
 */
@Component
public class RuleJsonCodec {

    private static final String COMPONENTS = "components";

    private final ObjectMapper mapper;

    public RuleJsonCodec(ObjectMapper mapper) {
        this.mapper = Objects.requireNonNull(mapper, "mapper");
    }

    public String writeParameters(Map<String, Long> parameters) {
        return write(parameters);
    }

    public Map<String, Long> readParameters(String json) {
        Map<?, ?> raw = read(json, Map.class);
        Map<String, Long> result = new HashMap<>();
        for (Map.Entry<?, ?> entry : raw.entrySet()) {
            result.put(String.valueOf(entry.getKey()), ((Number) entry.getValue()).longValue());
        }
        return result;
    }

    public String writeSnapshot(BuildSnapshot snapshot) {
        List<Map<String, Object>> components = new ArrayList<>();
        for (ComponentView component : snapshot.components()) {
            Map<String, Object> node = new HashMap<>();
            node.put("productId", component.productId().toString());
            node.put("category", component.category().name());
            node.put("name", component.name());
            node.put("quantity", component.quantity());
            node.put("specs", component.specs().asMap());
            components.add(node);
        }
        return write(Map.of(COMPONENTS, components));
    }

    public BuildSnapshot readSnapshot(String json) {
        Map<?, ?> root = asMap(read(json, Map.class));
        List<ComponentView> components = new ArrayList<>();
        for (Object item : asList(root.get(COMPONENTS))) {
            Map<?, ?> node = asMap(item);
            UUID productId = UUID.fromString(String.valueOf(node.get("productId")));
            ProductCategory category = ProductCategory.valueOf(String.valueOf(node.get("category")));
            String name = node.get("name") != null ? String.valueOf(node.get("name")) : category.name();
            int quantity = node.get("quantity") != null ? ((Number) node.get("quantity")).intValue() : 1;
            Map<String, ?> specs = stringMap(node.get("specs"));
            components.add(new ComponentView(productId, category, name, quantity, specs));
        }
        return new BuildSnapshot(components);
    }

    public String writeExpected(List<ExpectedFinding> expected) {
        List<Map<String, String>> nodes = expected.stream()
                .map(finding -> Map.of("kind", finding.kind().name(), "severity", finding.severity().name()))
                .toList();
        return write(nodes);
    }

    public List<ExpectedFinding> readExpected(String json) {
        List<ExpectedFinding> result = new ArrayList<>();
        for (Object item : asList(read(json, List.class))) {
            Map<?, ?> node = asMap(item);
            result.add(new ExpectedFinding(
                    FindingKind.valueOf(String.valueOf(node.get("kind"))),
                    Severity.valueOf(String.valueOf(node.get("severity")))));
        }
        return result;
    }

    private String write(Object value) {
        try {
            return mapper.writeValueAsString(value);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Failed to serialize JSON for rule: " + ex.getMessage(), ex);
        }
    }

    private <T> T read(String json, Class<T> target) {
        try {
            return mapper.readValue(json, target);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Failed to parse JSON for rule: " + ex.getMessage(), ex);
        }
    }

    private static Map<?, ?> asMap(Object object) {
        if (object instanceof Map<?, ?> map) {
            return map;
        }
        throw new IllegalStateException("Expected a JSON object, but found: " + object);
    }

    private static List<?> asList(Object object) {
        if (object instanceof List<?> list) {
            return list;
        }
        throw new IllegalStateException("Expected a JSON array, but found: " + object);
    }

    private static Map<String, Object> stringMap(Object rawSpecs) {
        if (rawSpecs == null) {
            return Map.of();
        }
        Map<?, ?> raw = asMap(rawSpecs);
        Map<String, Object> result = new HashMap<>();
        for (Map.Entry<?, ?> entry : raw.entrySet()) {
            result.put(String.valueOf(entry.getKey()), entry.getValue());
        }
        return result;
    }
}
