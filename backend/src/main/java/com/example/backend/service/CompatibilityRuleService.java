package com.example.backend.service;

import com.example.backend.dto.compatibility.CompatibilityRuleRequest;
import com.example.backend.dto.compatibility.CompatibilityRuleResponse;
import com.example.backend.dto.compatibility.RuleTestRequest;
import com.example.backend.dto.compatibility.RuleTestResponse;
import com.example.backend.dto.compatibility.SpecOption;
import com.example.backend.dto.compatibility.SpecRef;
import com.example.backend.entity.AuditLog;
import com.example.backend.entity.CompatibilityRule;
import com.example.backend.entity.Product;
import com.example.backend.entity.SpecDefinition;
import com.example.backend.entity.SpecValueType;
import com.example.backend.entity.Staff;
import com.example.backend.repository.AuditLogRepository;
import com.example.backend.repository.CompatibilityRuleRepository;
import com.example.backend.repository.ProductRepository;
import com.example.backend.repository.SpecDefinitionRepository;
import com.example.backend.repository.StaffRepository;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * Quản lý rule tương thích (FR-30, UC-04 bước 5–6): tạo, sửa, bật/tắt và chạy thử trên test case.
 * Rule không bị xoá, chỉ tắt. Quan hệ Checks (rule_specs) được đồng bộ tự động từ parameters.
 */
@Service
public class CompatibilityRuleService {
    private static final BigDecimal MAX_BASE_W = BigDecimal.valueOf(2000);
    private static final BigDecimal MAX_MARGIN = BigDecimal.valueOf(3);

    private final CompatibilityRuleRepository rules;
    private final SpecDefinitionRepository specs;
    private final ProductRepository products;
    private final CompatibilityService compatibility;
    private final StaffRepository staff;
    private final AuditLogRepository audit;

    public CompatibilityRuleService(CompatibilityRuleRepository rules, SpecDefinitionRepository specs,
                                    ProductRepository products, CompatibilityService compatibility,
                                    StaffRepository staff, AuditLogRepository audit) {
        this.rules = rules;
        this.specs = specs;
        this.products = products;
        this.compatibility = compatibility;
        this.staff = staff;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public List<CompatibilityRuleResponse> list() {
        return rules.findAll().stream()
                .sorted(Comparator.comparing(CompatibilityRule::getName))
                .map(CompatibilityRuleService::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<SpecOption> specOptions() {
        Map<String, List<SpecDefinition>> byCategory = specs.findAll().stream()
                .collect(Collectors.groupingBy(d -> d.getCategory().getCode()));
        return byCategory.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .map(entry -> new SpecOption(entry.getKey(), entry.getValue().get(0).getCategory().getName(),
                        entry.getValue().stream()
                                .sorted(Comparator.comparing(SpecDefinition::getSpecKey))
                                .map(d -> new SpecOption.Spec(d.getSpecKey(), d.getValueType().name(), d.getUnit()))
                                .toList()))
                .toList();
    }

    @Transactional
    public CompatibilityRuleResponse create(UUID staffId, CompatibilityRuleRequest request) {
        Staff actor = findStaff(staffId);
        if (request.name() == null) throw badRequest("name is required");
        if (rules.findByName(request.name()).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Rule name already exists");
        }
        Built built = build(request);
        CompatibilityRule rule = new CompatibilityRule(request.name(), severity(request), built.parameters());
        rule.getSpecs().addAll(built.specs());
        rules.save(rule);
        log(actor, "COMPATIBILITY_RULE_CREATED", rule);
        return toResponse(rule);
    }

    @Transactional
    public CompatibilityRuleResponse update(UUID staffId, UUID id, CompatibilityRuleRequest request) {
        Staff actor = findStaff(staffId);
        CompatibilityRule rule = findRule(id);
        if (request.name() != null && !request.name().equals(rule.getName())) {
            throw badRequest("Rule name cannot be changed");
        }
        Built built = build(request);
        rule.setSeverity(severity(request));
        rule.setParameters(built.parameters());
        rule.getSpecs().clear();
        rule.getSpecs().addAll(built.specs());
        log(actor, "COMPATIBILITY_RULE_UPDATED", rule);
        return toResponse(rule);
    }

    @Transactional
    public CompatibilityRuleResponse setActive(UUID staffId, UUID id, boolean active) {
        Staff actor = findStaff(staffId);
        CompatibilityRule rule = findRule(id);
        if (rule.isActive() != active) {
            rule.setActive(active);
            log(actor, active ? "COMPATIBILITY_RULE_ACTIVATED" : "COMPATIBILITY_RULE_DEACTIVATED", rule);
        }
        return toResponse(rule);
    }

    /** Chạy thử rule đã lưu (ruleId) hoặc bản nháp (rule) trên từng test case; không lưu gì. */
    @Transactional(readOnly = true)
    public RuleTestResponse test(RuleTestRequest request) {
        CompatibilityRule rule;
        if (request.ruleId() != null) {
            rule = findRule(request.ruleId());
        } else if (request.rule() != null) {
            String name = request.rule().name() == null ? "DRAFT_RULE" : request.rule().name();
            rule = new CompatibilityRule(name, severity(request.rule()), build(request.rule()).parameters());
        } else {
            throw badRequest("ruleId or rule is required");
        }

        Set<UUID> ids = request.cases().stream().flatMap(c -> c.productIds().stream()).collect(Collectors.toSet());
        Map<UUID, Product> found = products.findAllById(ids).stream()
                .collect(Collectors.toMap(Product::getId, Function.identity()));
        if (found.size() != ids.size()) throw badRequest("Some test products do not exist");

        List<RuleTestResponse.CaseResult> results = new ArrayList<>();
        for (int i = 0; i < request.cases().size(); i++) {
            RuleTestRequest.Case testCase = request.cases().get(i);
            List<Product> parts = testCase.productIds().stream().distinct().map(found::get).toList();
            var result = compatibility.checkRule(rule, parts);
            String status = result == null ? "NOT_APPLICABLE" : result.status();
            String message = result == null ? "Rule không áp dụng: test case thiếu loại linh kiện mà rule so sánh." : result.message();
            Boolean passed = testCase.expected() == null ? null : testCase.expected().equals(status);
            results.add(new RuleTestResponse.CaseResult(i + 1, status, message, testCase.expected(), passed));
        }
        boolean allPassed = results.stream().allMatch(r -> r.passed() == null || r.passed());
        return new RuleTestResponse(allPassed, results);
    }

    // ---------- validate và dựng parameters

    private record Built(Map<String, Object> parameters, Set<SpecDefinition> specs) {}

    private Built build(CompatibilityRuleRequest request) {
        Map<String, SpecDefinition> catalog = specs.findAll().stream()
                .collect(Collectors.toMap(d -> key(d.getCategory().getCode(), d.getSpecKey()), Function.identity()));
        Set<SpecDefinition> used = new LinkedHashSet<>();
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("type", request.type());
        params.put("label", request.label().trim());
        if (request.unit() != null && !request.unit().isBlank()) params.put("unit", request.unit().trim());

        switch (request.type()) {
            case "MATCH", "AT_LEAST" -> {
                if (request.left() == null || request.right() == null) throw badRequest("left and right are required");
                boolean numeric = "AT_LEAST".equals(request.type());
                SpecDefinition left = spec(catalog, request.left(), numeric);
                SpecDefinition right = spec(catalog, request.right(), numeric);
                if (left.getCategory().getId().equals(right.getCategory().getId())) {
                    throw badRequest("left and right must belong to different categories");
                }
                used.add(left);
                used.add(right);
                params.put("left", ref(left));
                params.put("right", ref(right));
            }
            case "POWER_BUDGET" -> {
                if (request.consumers() == null || request.consumers().isEmpty() || request.supply() == null) {
                    throw badRequest("consumers and supply are required");
                }
                SpecDefinition supply = spec(catalog, request.supply(), true);
                List<Map<String, String>> consumers = new ArrayList<>();
                Set<String> consumerCategories = new LinkedHashSet<>();
                for (SpecRef consumerRef : request.consumers()) {
                    SpecDefinition consumer = spec(catalog, consumerRef, true);
                    String category = consumer.getCategory().getCode();
                    if (category.equals(supply.getCategory().getCode())) throw badRequest("supply category cannot be a consumer");
                    if (!consumerCategories.add(category)) throw badRequest("each consumer category may appear once");
                    used.add(consumer);
                    consumers.add(ref(consumer));
                }
                BigDecimal baseW = request.baseW() == null ? BigDecimal.ZERO : request.baseW();
                BigDecimal margin = request.margin() == null ? BigDecimal.ONE : request.margin();
                if (baseW.signum() < 0 || baseW.compareTo(MAX_BASE_W) > 0) throw badRequest("baseW must be between 0 and 2000");
                if (margin.signum() <= 0 || margin.compareTo(MAX_MARGIN) > 0) throw badRequest("margin must be greater than 0 and at most 3");
                used.add(supply);
                params.put("consumers", consumers);
                params.put("supply", ref(supply));
                params.put("baseW", baseW);
                params.put("margin", margin);
            }
            default -> throw badRequest("Unsupported rule type");
        }
        return new Built(params, used);
    }

    private static SpecDefinition spec(Map<String, SpecDefinition> catalog, SpecRef ref, boolean numeric) {
        SpecDefinition definition = catalog.get(key(ref.category(), ref.spec()));
        if (definition == null) throw badRequest("Unknown specification " + ref.category() + "." + ref.spec());
        if (numeric && definition.getValueType() != SpecValueType.NUMBER) {
            throw badRequest(ref.category() + "." + ref.spec() + " must be a NUMBER specification");
        }
        return definition;
    }

    private static Map<String, String> ref(SpecDefinition definition) {
        Map<String, String> ref = new LinkedHashMap<>();
        ref.put("category", definition.getCategory().getCode());
        ref.put("spec", definition.getSpecKey());
        return ref;
    }

    private static String key(String category, String spec) {
        return category.trim().toUpperCase(Locale.ROOT) + "." + spec.trim();
    }

    private static CompatibilityRule.Severity severity(CompatibilityRuleRequest request) {
        return CompatibilityRule.Severity.valueOf(request.severity());
    }

    // ---------- tiện ích

    private CompatibilityRule findRule(UUID id) {
        return rules.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Rule not found"));
    }

    private Staff findStaff(UUID staffId) {
        return staff.findById(staffId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "Staff account required"));
    }

    private void log(Staff actor, String action, CompatibilityRule rule) {
        audit.save(new AuditLog(actor.getUser(), action, "COMPATIBILITY_RULE", rule.getId().toString()));
    }

    private static ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }

    private static CompatibilityRuleResponse toResponse(CompatibilityRule rule) {
        return new CompatibilityRuleResponse(rule.getId(), rule.getName(), rule.getSeverity().name(), rule.isActive(),
                rule.getParameters());
    }
}
