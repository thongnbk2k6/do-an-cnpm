package vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.out.golden;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Component;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.port.out.GoldenCaseSourcePort;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.BuildSnapshot;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.ComponentView;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.FindingKind;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.ProductCategory;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.Severity;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.SpecValues;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.ExpectedFinding;

/** Loads the same built-in golden scenarios for CI and the runtime rule activation gate. */
@Component
public class GoldenCaseSourceAdapter implements GoldenCaseSourcePort {
    private final ObjectMapper mapper;

    public GoldenCaseSourceAdapter(ObjectMapper mapper) {
        this.mapper = Objects.requireNonNull(mapper, "mapper");
    }

    @Override
    public List<GoldenCase> goldenCasesOf(String ruleCode) {
        Objects.requireNonNull(ruleCode, "ruleCode");
        if (!ruleCode.matches("[A-Z][A-Z0-9_]{0,63}")) {
            throw new IllegalArgumentException("Invalid golden rule code: " + ruleCode);
        }
        String path = "compatibility/golden/" + ruleCode + ".json";
        ClassLoader loader = Thread.currentThread().getContextClassLoader();
        if (loader == null) {
            loader = getClass().getClassLoader();
        }
        try (InputStream in = loader.getResourceAsStream(path)) {
            if (in == null) {
                throw new IOException("Resource does not exist");
            }
            JsonNode root = mapper.readTree(in);
            if (root == null || !root.isObject() || !ruleCode.equals(requiredText(root, "ruleCode"))) {
                throw new IllegalArgumentException("The suite ruleCode must match " + ruleCode);
            }
            JsonNode cases = requiredArray(root, "cases");
            if (cases.isEmpty()) {
                throw new IllegalArgumentException("The suite must contain at least one case");
            }
            List<GoldenCase> result = new ArrayList<>();
            for (JsonNode scenario : cases) {
                List<ComponentView> components = new ArrayList<>();
                for (JsonNode component : requiredArray(scenario, "components")) {
                    components.add(readComponent(component));
                }
                List<ExpectedFinding> expected = new ArrayList<>();
                for (JsonNode finding : requiredArray(scenario, "expected")) {
                    expected.add(new ExpectedFinding(FindingKind.valueOf(requiredText(finding, "kind")),
                            Severity.valueOf(requiredText(finding, "severity"))));
                }
                result.add(new GoldenCase(requiredText(scenario, "name"), new BuildSnapshot(components), expected,
                        readParameters(scenario.get("parameters")), Tag.valueOf(requiredText(scenario, "tag"))));
            }
            return List.copyOf(result);
        } catch (IOException | IllegalArgumentException ex) {
            throw new IllegalStateException("Cannot load golden suite " + path + ": " + ex.getMessage(), ex);
        }
    }

    private static ComponentView readComponent(JsonNode component) {
        UUID productId = UUID.fromString(requiredText(component, "productId"));
        ProductCategory category = ProductCategory.valueOf(requiredText(component, "category"));
        JsonNode quantity = component.get("quantity");
        if (quantity == null || !quantity.isIntegralNumber() || !quantity.canConvertToInt() || quantity.intValue() < 1) {
            throw new IllegalArgumentException("Component quantity must be a positive integer");
        }
        JsonNode specNode = component.get("specs");
        if (specNode == null || !specNode.isObject()) {
            throw new IllegalArgumentException("Component specs must be an object");
        }
        Map<String, String> specs = new HashMap<>();
        for (Map.Entry<String, JsonNode> field : specNode.properties()) {
            JsonNode value = field.getValue();
            if (!value.isValueNode()) {
                throw new IllegalArgumentException("Specification values must be scalar");
            }
            if (!value.isNull()) {
                specs.put(field.getKey(), value.asText());
            }
        }
        return new ComponentView(productId, category, requiredText(component, "name"), quantity.intValue(),
                SpecValues.of(specs));
    }

    private static Map<String, Long> readParameters(JsonNode node) {
        if (node == null) {
            return Map.of();
        }
        if (!node.isObject()) {
            throw new IllegalArgumentException("Case parameters must be an object");
        }
        Map<String, Long> parameters = new HashMap<>();
        for (Map.Entry<String, JsonNode> field : node.properties()) {
            JsonNode value = field.getValue();
            if (!value.isIntegralNumber() || !value.canConvertToLong()) {
                throw new IllegalArgumentException("Case parameter " + field.getKey() + " must be an integer");
            }
            parameters.put(field.getKey(), value.longValue());
        }
        return Map.copyOf(parameters);
    }

    private static JsonNode requiredArray(JsonNode node, String key) {
        JsonNode value = node.get(key);
        if (value == null || !value.isArray()) {
            throw new IllegalArgumentException(key + " must be an array");
        }
        return value;
    }

    private static String requiredText(JsonNode node, String key) {
        JsonNode value = node.get(key);
        if (value == null || !value.isTextual() || value.textValue().isBlank()) {
            throw new IllegalArgumentException(key + " must be non-blank text");
        }
        return value.textValue();
    }
}
