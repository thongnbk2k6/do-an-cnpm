package com.example.backend.service;

import com.example.backend.dto.ai.AiBuildResponse;
import com.example.backend.dto.ai.AiConstraints;
import com.example.backend.dto.ai.ExtractRequest;
import com.example.backend.dto.ai.ExtractResponse;
import com.example.backend.dto.ai.Purpose;
import com.example.backend.entity.Product;
import com.example.backend.integration.llm.LlmException;
import com.example.backend.integration.llm.LlmGateway;
import com.example.backend.repository.ProductRepository;
import com.example.backend.service.CompatibilityService.CompatibilityResult;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

/**
 * Luồng AI Builder (UC-02, SD-01).
 * LLM chỉ dùng để trích ràng buộc từ câu tự nhiên (extract); chọn linh kiện, ép ngân sách và kiểm tra
 * tương thích là logic tất định (recommend), nên mọi sản phẩm trả về đều có thật trong catalog (NFR-29)
 * và đã qua cùng bộ kiểm tra với Manual Builder (NFR-30).
 */
@Service
public class RecommendationService {
    private static final Logger log = LoggerFactory.getLogger(RecommendationService.class);

    static final long MIN_BUDGET = 5_000_000L;
    static final long MAX_BUDGET = 200_000_000L;
    /** Cho phép vượt ngân sách tối đa 5% (NFR-31). */
    static final double TOLERANCE = 0.05;
    static final int MAX_REPAIR_ROUNDS = 3;

    /** Thứ tự chọn: món sau phụ thuộc món trước (socket, loại RAM, công suất, kích thước). */
    static final List<String> PICK_ORDER =
            List.of("CPU", "MAINBOARD", "RAM", "GPU", "PSU", "COOLER", "STORAGE", "CASE");
    /** Khi vượt ngân sách thì hạ cấp món ít ảnh hưởng hiệu năng trước. */
    static final List<String> DOWNGRADE_ORDER =
            List.of("CASE", "COOLER", "STORAGE", "PSU", "RAM", "MAINBOARD", "CPU", "GPU");
    static final Set<String> CATEGORIES = Set.copyOf(PICK_ORDER);
    /** Rule tương thích → loại linh kiện cần thay khi rule báo lỗi. */
    private static final Map<String, String> CULPRIT = Map.of(
            "CPU_MAINBOARD_SOCKET", "MAINBOARD",
            "RAM_MAINBOARD_TYPE", "RAM",
            "PSU_WATTAGE", "PSU",
            "PSU_POWER_BUDGET", "PSU");

    /** Tỉ lệ ngân sách theo mục đích, thứ tự giống PICK_ORDER: CPU, MAIN, RAM, GPU, PSU, COOLER, STORAGE, CASE. */
    private static final Map<Purpose, double[]> RATIOS = new EnumMap<>(Map.of(
            Purpose.GAMING,      new double[]{0.20, 0.12, 0.08, 0.38, 0.07, 0.03, 0.07, 0.05},
            Purpose.WORKSTATION, new double[]{0.28, 0.13, 0.12, 0.25, 0.07, 0.03, 0.08, 0.04},
            Purpose.OFFICE,      new double[]{0.30, 0.20, 0.13, 0.00, 0.10, 0.04, 0.15, 0.08},
            Purpose.DEV,         new double[]{0.27, 0.15, 0.14, 0.12, 0.08, 0.05, 0.12, 0.07},
            Purpose.STREAMING,   new double[]{0.25, 0.12, 0.10, 0.30, 0.07, 0.03, 0.08, 0.05},
            Purpose.AI,          new double[]{0.18, 0.11, 0.12, 0.42, 0.07, 0.02, 0.06, 0.02}));

    private static final Map<Purpose, String> PURPOSE_LABEL = new EnumMap<>(Map.of(
            Purpose.GAMING, "gaming",
            Purpose.WORKSTATION, "đồ hoạ / render",
            Purpose.OFFICE, "văn phòng / học tập",
            Purpose.DEV, "lập trình",
            Purpose.STREAMING, "stream / dựng video",
            Purpose.AI, "học máy / AI"));

    private static final Map<String, String> CATEGORY_LABEL = Map.of(
            "CPU", "CPU", "MAINBOARD", "Mainboard", "RAM", "RAM", "GPU", "Card đồ hoạ",
            "PSU", "Nguồn", "COOLER", "Tản nhiệt", "STORAGE", "Ổ cứng", "CASE", "Vỏ case");

    static final String SYSTEM_PROMPT = """
            Bạn là bộ trích yêu cầu build PC cho một cửa hàng linh kiện ở Việt Nam.
            Đọc câu của khách (và ràng buộc "previous" nếu có) rồi CHỈ trả về một object JSON theo schema:
            {
              "budget": number | null,
              "purpose": "GAMING" | "WORKSTATION" | "OFFICE" | "DEV" | "STREAMING" | "AI" | null,
              "cpuBrand": "AMD" | "Intel" | null,
              "gpuBrand": "NVIDIA" | "AMD" | null,
              "resolution": "1080p" | "1440p" | "4K" | null,
              "priorities": string[],
              "owned": string[]
            }
            Quy tắc:
            - budget tính bằng VND: "25 triệu", "25tr", "25m" -> 25000000.
            - Không đoán. Thông tin khách không nói thì để null hoặc [].
            - Chơi game -> GAMING; đồ hoạ, render, 3D -> WORKSTATION; văn phòng, học tập -> OFFICE;
              lập trình, code -> DEV; stream, dựng video -> STREAMING; học máy, chạy model AI -> AI.
            - "2K" là 1440p. Ryzen -> AMD; Core i3/i5/i7/i9 -> Intel; RTX/GeForce -> NVIDIA; Radeon/RX -> AMD.
            - priorities: ví dụ "GPU", "CPU", "Chạy êm", "Nhỏ gọn", "RGB", "Dễ nâng cấp".
            - owned: linh kiện khách đã có, dùng mã CPU, MAINBOARD, RAM, GPU, STORAGE, PSU, CASE, COOLER.
            - Nếu có "previous": giữ giá trị cũ mà khách không nhắc lại;
              "rẻ hơn X" -> budget = previous.budget - X; "thêm X" -> budget = previous.budget + X;
              "ưu tiên GPU" -> thêm "GPU" vào priorities.
            - Chỉ trả JSON, không giải thích.
            """;

    private final LlmGateway llm;
    private final JsonMapper jsonMapper;
    private final ProductRepository products;
    private final CompatibilityService compatibility;

    public RecommendationService(LlmGateway llm, JsonMapper jsonMapper, ProductRepository products,
                                 CompatibilityService compatibility) {
        this.llm = llm;
        this.jsonMapper = jsonMapper;
        this.products = products;
        this.compatibility = compatibility;
    }

    // ------------------------------------------------------------------ Bước 4: trích ràng buộc

    /** POST /ai/constraints – trích ràng buộc từ câu tự nhiên (FR-AI-02, AI-04, AI-11). */
    public ExtractResponse extract(ExtractRequest request) {
        AiConstraints previous = request.previous();
        AiConstraints parsed;
        try {
            String raw = llm.completeJson(SYSTEM_PROMPT, userMessage(request));
            parsed = parseConstraints(raw);
        } catch (LlmException | JacksonException e) {
            // FR-AI-06: lỗi / timeout / JSON sai → giữ yêu cầu, FE mở Guided Form
            log.warn("AI constraint extraction fell back: {}", e.getMessage());
            return ExtractResponse.fallback(previous, request.prompt());
        }
        AiConstraints merged = parsed.mergeOnto(previous);
        if (!merged.isComplete()) {
            return ExtractResponse.needsInfo(merged, questionFor(merged.missing()), request.prompt());
        }
        return ExtractResponse.confirm(merged, request.prompt());
    }

    private String userMessage(ExtractRequest request) {
        String previous = request.previous() == null ? "null" : jsonMapper.writeValueAsString(request.previous());
        return "previous: " + previous + "\nkhách: " + request.prompt();
    }

    /** Không tin output của LLM: đọc từng trường, giá trị sai thì bỏ (null). */
    AiConstraints parseConstraints(String raw) {
        Object node = jsonMapper.readValue(stripCodeFence(raw), Object.class);
        if (!(node instanceof Map<?, ?> map)) {
            throw new LlmException("LLM output is not a JSON object");
        }
        return new AiConstraints(
                toBudget(map.get("budget")),
                toPurpose(map.get("purpose")),
                normalize(map.get("cpuBrand"), Map.of("AMD", "AMD", "INTEL", "Intel")),
                normalize(map.get("gpuBrand"), Map.of("NVIDIA", "NVIDIA", "AMD", "AMD")),
                normalize(map.get("resolution"),
                        Map.of("1080P", "1080p", "1440P", "1440p", "2K", "1440p", "4K", "4K")),
                toStrings(map.get("priorities"), 10),
                toStrings(map.get("owned"), CATEGORIES.size()).stream()
                        .map(s -> s.toUpperCase(Locale.ROOT))
                        .filter(CATEGORIES::contains)
                        .toList());
    }

    private static String stripCodeFence(String raw) {
        String s = raw.strip();
        if (s.startsWith("```")) {
            s = s.replaceFirst("^```[a-zA-Z]*\\s*", "").replaceFirst("\\s*```$", "");
        }
        return s;
    }

    private static Long toBudget(Object value) {
        long budget;
        if (value instanceof Number n) {
            budget = n.longValue();
        } else if (value instanceof String s && !s.replaceAll("[^0-9]", "").isEmpty()) {
            try {
                budget = Long.parseLong(s.replaceAll("[^0-9]", ""));
            } catch (NumberFormatException e) {
                return null;
            }
        } else {
            return null;
        }
        return budget >= MIN_BUDGET && budget <= MAX_BUDGET ? budget : null;
    }

    private static Purpose toPurpose(Object value) {
        if (!(value instanceof String s)) return null;
        try {
            return Purpose.valueOf(s.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /** Đưa giá trị về dạng chuẩn theo bảng; không có trong bảng thì null. */
    private static String normalize(Object value, Map<String, String> allowed) {
        if (!(value instanceof String s)) return null;
        return allowed.get(s.trim().toUpperCase(Locale.ROOT));
    }

    private static List<String> toStrings(Object value, int limit) {
        if (!(value instanceof List<?> list)) return List.of();
        List<String> result = new ArrayList<>();
        for (Object item : list) {
            if (item instanceof String s && !s.isBlank() && s.length() <= 40 && !result.contains(s.trim())) {
                result.add(s.trim());
            }
            if (result.size() == limit) break;
        }
        return List.copyOf(result);
    }

    /** Câu hỏi lại khi thiếu thông tin (AI-04). FE tự hiện chip 15/25/40 triệu. */
    private static String questionFor(List<String> missing) {
        List<String> parts = new ArrayList<>();
        if (missing.contains("budget")) parts.add("ngân sách dự kiến khoảng bao nhiêu");
        if (missing.contains("purpose")) parts.add("bạn dùng máy chủ yếu để chơi game, đồ hoạ, văn phòng hay lập trình");
        String q = String.join(" và ", parts);
        return Character.toUpperCase(q.charAt(0)) + q.substring(1) + "?";
    }

    // ------------------------------------------------------------------ Bước 5: tạo build

    /** POST /ai/builds – tạo build từ ràng buộc đã xác nhận (FR-AI-03..05, AI-06..10). Không gọi LLM. */
    @Transactional(readOnly = true)
    public AiBuildResponse recommend(AiConstraints constraints) {
        return new BuildRun(constraints, poolByCategory()).run();
    }

    /** Sản phẩm active, còn hàng, gom theo category và sắp theo giá (rồi id để kết quả ổn định). */
    private Map<String, List<Product>> poolByCategory() {
        return products.findAllActiveInStock().stream()
                .sorted(Comparator.comparingLong(Product::getPrice).thenComparing(p -> p.getId().toString()))
                .collect(Collectors.groupingBy(RecommendationService::categoryOf, LinkedHashMap::new, Collectors.toList()));
    }

    /** Trạng thái của một lần tạo build. */
    private final class BuildRun {
        private final AiConstraints c;
        private final Map<String, List<Product>> pool;
        private final Map<String, Double> ratios;
        private final Map<String, Product> build = new LinkedHashMap<>();
        private final Set<UUID> excluded = new HashSet<>();
        private final Set<String> tradeOffs = new LinkedHashSet<>();
        private final long limit;
        private boolean needIntegratedGraphics;
        /** Rule ước tính công suất (FR-16); null khi rule không bật thì không ràng buộc. */
        private final CompatibilityService.PowerBudget power;

        BuildRun(AiConstraints constraints, Map<String, List<Product>> pool) {
            this.c = constraints;
            this.pool = pool;
            this.ratios = ratiosFor(constraints);
            this.limit = Math.round(constraints.budget() * (1 + TOLERANCE));
            this.needIntegratedGraphics = ratios.get("GPU") == 0 && !ownedCategories(c).contains("GPU");
            this.power = compatibility.powerBudget().orElse(null);
        }

        AiBuildResponse run() {
            // 1–2. chọn từng món theo thứ tự phụ thuộc
            for (String cat : PICK_ORDER) {
                if (ratios.get(cat) > 0) pickClosestToTarget(cat);
            }
            // máy không card rời mà không còn CPU có iGPU → buộc thêm GPU
            if (needIntegratedGraphics && build.containsKey("CPU") && !hasIntegratedGraphics(build.get("CPU"))) {
                needIntegratedGraphics = false;
                ratios.put("GPU", 0.10);
                tradeOffs.add("Không còn CPU có đồ hoạ tích hợp phù hợp, đã thêm card đồ hoạ rời.");
                pickClosestToTarget("GPU");
                if (build.containsKey("PSU") && !fits("PSU", build.get("PSU"))) pickClosestToTarget("PSU");
            }
            // 3. ép về ngân sách
            fitBudget();
            // 4. kiểm tra tương thích, tự sửa tối đa 3 vòng (AI-07)
            repair();
            // 5. kết quả
            return response();
        }

        // ---------- chọn món

        private void pickClosestToTarget(String cat) {
            long target = Math.round(c.budget() * ratios.get(cat));
            preferredCandidates(cat).stream()
                    .min(Comparator.comparingLong((Product p) -> Math.abs(p.getPrice() - target))
                            .thenComparing(p -> p.getId().toString()))
                    .ifPresentOrElse(p -> build.put(cat, p), () -> build.remove(cat));
        }

        /** Ứng viên hợp lệ; nếu có ứng viên khớp sở thích (hãng, NVMe, iGPU) thì chỉ lấy nhóm đó. */
        private List<Product> preferredCandidates(String cat) {
            List<Product> all = candidates(cat);
            Predicate<Product> preference = preference(cat);
            List<Product> preferred = all.stream().filter(preference).toList();
            if (!preferred.isEmpty() || all.isEmpty()) return preferred;
            if ("CPU".equals(cat) && c.cpuBrand() != null) {
                tradeOffs.add("Không còn CPU " + c.cpuBrand() + " phù hợp, đã chọn hãng khác.");
            } else if ("GPU".equals(cat) && c.gpuBrand() != null) {
                tradeOffs.add("Không còn card đồ hoạ " + c.gpuBrand() + " phù hợp, đã chọn hãng khác.");
            }
            return all;
        }

        private Predicate<Product> preference(String cat) {
            return switch (cat) {
                case "CPU" -> p -> (c.cpuBrand() == null || c.cpuBrand().equalsIgnoreCase(cpuVendor(p)))
                        && (!needIntegratedGraphics || hasIntegratedGraphics(p));
                case "GPU" -> p -> c.gpuBrand() == null || c.gpuBrand().equalsIgnoreCase(gpuVendor(p));
                case "STORAGE" -> p -> !"HDD".equalsIgnoreCase(text(p, "type"));
                default -> p -> true;
            };
        }

        /** Sản phẩm cùng loại, chưa bị loại, khớp với các món khác đang có trong build. */
        private List<Product> candidates(String cat) {
            return candidates(cat, build);
        }

        private List<Product> candidates(String cat, Map<String, Product> parts) {
            return pool.getOrDefault(cat, List.of()).stream()
                    .filter(p -> !excluded.contains(p.getId()))
                    .filter(p -> fits(cat, p, parts))
                    .toList();
        }

        private boolean fits(String cat, Product p) {
            return fits(cat, p, build);
        }

        /** Ràng buộc giữa các món (2 chiều). Thiếu thông số thì không chặn; CompatibilityService sẽ báo UNKNOWN. */
        private boolean fits(String cat, Product p, Map<String, Product> parts) {
            Product cpu = other(parts, cat, "CPU"), board = other(parts, cat, "MAINBOARD");
            Product ram = other(parts, cat, "RAM"), gpu = other(parts, cat, "GPU");
            Product psu = other(parts, cat, "PSU"), cooler = other(parts, cat, "COOLER");
            Product pcCase = other(parts, cat, "CASE");
            return switch (cat) {
                case "CPU" -> same(p, "socket", board, "socket") && listHas(cooler, "sockets", p, "socket")
                        && powerFits(cat, p, parts);
                case "MAINBOARD" -> same(p, "socket", cpu, "socket") && same(p, "ramType", ram, "ramType")
                        && listHas(pcCase, "formFactors", p, "formFactor");
                case "RAM" -> same(p, "ramType", board, "ramType");
                case "GPU" -> atLeast(psu, "wattage", p, "recommendedPsuW")
                        && atLeast(pcCase, "maxGpuLengthMm", p, "lengthMm") && powerFits(cat, p, parts);
                case "PSU" -> atLeast(p, "wattage", gpu, "recommendedPsuW") && powerFits(cat, p, parts);
                case "COOLER" -> listHas(p, "sockets", cpu, "socket");
                case "CASE" -> listHas(p, "formFactors", board, "formFactor")
                        && atLeast(p, "maxGpuLengthMm", gpu, "lengthMm");
                default -> true;
            };
        }

        /** Nguồn (đã chọn hoặc đang xét) phải ≥ công suất ước tính khi thay món cat bằng p. Thiếu số liệu thì không chặn. */
        private boolean powerFits(String cat, Product p, Map<String, Product> parts) {
            if (power == null) return true;
            Map<String, Product> next = new HashMap<>(parts);
            next.put(cat, p);
            Product psu = next.get(power.supply().category());
            if (psu == null || !power.hasConsumer(next.values())) return true;
            BigDecimal supply = power.supplyWatts(psu);
            Long required = power.requiredWatts(next.values());
            return supply == null || required == null || supply.compareTo(BigDecimal.valueOf(required)) >= 0;
        }

        private static Product other(Map<String, Product> parts, String self, String cat) {
            return self.equals(cat) ? null : parts.get(cat);
        }

        // ---------- ngân sách

        /**
         * Hạ cấp từng bước (món ít quan trọng trước) cho tới khi tổng ≤ đúng ngân sách.
         * Mức vượt 5% chỉ dùng để quyết định có báo "chưa đủ ngân sách" hay không, không dùng để nới khi chọn,
         * nhờ vậy giảm ngân sách (AI-09 "rẻ hơn 3 triệu") luôn cho build rẻ hơn nếu catalog có lựa chọn rẻ hơn.
         */
        private void fitBudget() {
            boolean changed = true;
            while (total() > c.budget() && changed) {
                changed = false;
                for (String cat : DOWNGRADE_ORDER) {
                    Map<String, Product> cheaper = cheaperVariant(cat);
                    if (cheaper != null) {
                        for (String changedCat : PICK_ORDER) {
                            if (cheaper.get(changedCat) != build.get(changedCat)) {
                                tradeOffs.add("Đã hạ " + label(changedCat) + " xuống mẫu rẻ hơn để vừa ngân sách.");
                            }
                        }
                        build.clear();
                        build.putAll(cheaper);
                        changed = true;
                        break;
                    }
                }
            }
        }

        /**
         * Thử đổi món {@code cat} sang mẫu rẻ hơn (rẻ hơn ít nhất trước). Nếu việc đổi làm lệch món khác
         * (ví dụ mainboard DDR4 không khớp RAM DDR5) thì chọn lại món bị lệch bằng mẫu rẻ nhất còn khớp.
         * Trả về build mới nếu tổng giá giảm, ngược lại null.
         */
        private Map<String, Product> cheaperVariant(String cat) {
            Product current = build.get(cat);
            if (current == null) return null;
            List<Product> cheaper = pool.getOrDefault(cat, List.of()).stream()
                    .filter(p -> !excluded.contains(p.getId()) && p.getPrice() < current.getPrice())
                    .sorted(Comparator.comparingLong(Product::getPrice).reversed()
                            .thenComparing(p -> p.getId().toString()))
                    .toList();
            long before = total();
            for (Product option : cheaper) {
                Map<String, Product> trial = new LinkedHashMap<>(build);
                trial.put(cat, option);
                if (relinkDependents(trial, cat) && sum(trial) < before) return trial;
            }
            return null;
        }

        /** Chọn lại các món không còn khớp sau khi đổi {@code changed}; false nếu có món không thay được. */
        private boolean relinkDependents(Map<String, Product> trial, String changed) {
            for (String other : PICK_ORDER) {
                if (other.equals(changed) || !trial.containsKey(other)) continue;
                if (fits(other, trial.get(other), trial)) continue;
                Optional<Product> fix = candidates(other, trial).stream().findFirst(); // pool đã sắp theo giá tăng dần
                if (fix.isEmpty()) return false;
                trial.put(other, fix.get());
            }
            return PICK_ORDER.stream().filter(trial::containsKey).allMatch(cat -> fits(cat, trial.get(cat), trial));
        }

        private static long sum(Map<String, Product> parts) {
            return parts.values().stream().mapToLong(Product::getPrice).sum();
        }

        // ---------- sửa tương thích

        /** Món gây lỗi bị loại và thay bằng món cùng loại: đắt nhất còn vừa ngân sách, không có thì rẻ nhất. */
        private void repair() {
            for (int round = 0; round < MAX_REPAIR_ROUNDS; round++) {
                List<CompatibilityResult> warnings = check().stream()
                        .filter(r -> "WARNING".equals(r.status()) || "ERROR".equals(r.status())).toList();
                if (warnings.isEmpty()) return;
                boolean changed = false;
                for (CompatibilityResult warning : warnings) {
                    String cat = CULPRIT.get(warning.rule());
                    Product current = cat == null ? null : build.get(cat);
                    if (current == null) continue;
                    excluded.add(current.getId());
                    long room = c.budget() - (total() - current.getPrice());
                    List<Product> options = candidates(cat);
                    Optional<Product> replacement = options.stream()
                            .filter(p -> p.getPrice() <= room)
                            .max(Comparator.comparingLong(Product::getPrice).thenComparing(p -> p.getId().toString()))
                            .or(() -> options.stream().findFirst());
                    if (replacement.isPresent()) {
                        build.put(cat, replacement.get());
                        tradeOffs.add("Đã thay " + label(cat) + " để các linh kiện tương thích với nhau.");
                        changed = true;
                    }
                }
                if (!changed) return;
            }
        }

        private List<CompatibilityResult> check() {
            return compatibility.check(new ArrayList<>(build.values()));
        }

        // ---------- kết quả

        private AiBuildResponse response() {
            List<AiBuildResponse.Issue> issues = check().stream()
                    .filter(r -> !"PASS".equals(r.status()))
                    .map(r -> new AiBuildResponse.Issue(r.rule(), r.status(), r.message()))
                    .toList();
            boolean hasWarning = issues.stream().anyMatch(i -> "WARNING".equals(i.status()) || "ERROR".equals(i.status()));

            List<String> unmet = new ArrayList<>();
            for (String cat : PICK_ORDER) {
                if (ratios.get(cat) > 0 && !build.containsKey(cat)) {
                    unmet.add("Không còn " + label(cat) + " phù hợp trong kho.");
                }
            }
            long total = total();
            if (total > limit) {
                unmet.add("Ngân sách " + vnd(c.budget()) + " chưa đủ: cấu hình rẻ nhất tìm được là " + vnd(total)
                        + ". Hãy tăng ngân sách hoặc bớt yêu cầu.");
            }
            if (build.isEmpty()) {
                unmet.add("Không tạo được build từ hàng đang có. Bạn có thể tự chọn trong Manual Builder.");
            }

            List<String> allTradeOffs = new ArrayList<>();
            allocationNote().ifPresent(allTradeOffs::add);
            for (String cat : ownedCategories(c)) allTradeOffs.add("Bỏ qua " + label(cat) + " vì bạn đã có.");
            allTradeOffs.addAll(tradeOffs);

            List<AiBuildResponse.Item> items = PICK_ORDER.stream()
                    .filter(build::containsKey)
                    .map(cat -> {
                        Product p = build.get(cat);
                        return new AiBuildResponse.Item(p.getId(), cat, p.getName(), p.getPrice(), 1, reasonFor(cat, p));
                    })
                    .toList();
            boolean valid = !build.isEmpty() && !hasWarning && unmet.isEmpty();
            String summary = "Cấu hình " + PURPOSE_LABEL.get(c.purpose()) + " cho ngân sách " + vnd(c.budget())
                    + ", tổng " + vnd(total) + ".";
            return new AiBuildResponse(items, total, c.budget(), valid, issues,
                    List.copyOf(allTradeOffs), List.copyOf(unmet), summary);
        }

        /** Trade-off chính: loại linh kiện được dồn nhiều ngân sách nhất. */
        private Optional<String> allocationNote() {
            return ratios.entrySet().stream()
                    .filter(e -> build.containsKey(e.getKey()))
                    .max(Map.Entry.comparingByValue())
                    .map(e -> "Dồn khoảng " + Math.round(e.getValue() * 100) + "% ngân sách cho " + label(e.getKey())
                            + " vì mục đích " + PURPOSE_LABEL.get(c.purpose()) + ".");
        }

        private String reasonFor(String cat, Product p) {
            String reason = switch (cat) {
                case "CPU" -> join(num(p, "cores"), " nhân / ", num(p, "threads"), " luồng, socket ", text(p, "socket"), ".");
                case "MAINBOARD" -> join("Chipset ", text(p, "chipset"), ", khớp socket ", text(p, "socket"),
                        ", hỗ trợ ", text(p, "ramType"), ".");
                case "RAM" -> join(num(p, "capacityGB"), "GB ", text(p, "ramType"), " ", num(p, "speedMHz"), "MHz.");
                case "GPU" -> join(text(p, "chipset"), " ", num(p, "vramGB"), "GB VRAM",
                        c.resolution() != null ? ", phù hợp màn " + c.resolution() : "", ".");
                case "PSU" -> join(num(p, "wattage"), "W ", text(p, "efficiency"), ", đủ công suất cho hệ thống.");
                case "COOLER" -> join("Tản ", text(p, "type"), ", hỗ trợ socket ",
                        build.containsKey("CPU") ? text(build.get("CPU"), "socket") : null, ".");
                case "STORAGE" -> join(text(p, "type"), " ", num(p, "capacityGB"), "GB.");
                case "CASE" -> join(text(p, "type"), ", vừa mainboard ",
                        build.containsKey("MAINBOARD") ? text(build.get("MAINBOARD"), "formFactor") : null, ".");
                default -> null;
            };
            return reason != null ? reason : "Phù hợp ngân sách và tương thích với các linh kiện còn lại.";
        }

        private long total() {
            return sum(build);
        }
    }

    // ------------------------------------------------------------------ hàm phụ

    /** Tỉ lệ ngân sách sau khi áp ưu tiên, độ phân giải và linh kiện đã có; tổng = 1. */
    static Map<String, Double> ratiosFor(AiConstraints c) {
        double[] base = RATIOS.get(c.purpose());
        Map<String, Double> ratios = new LinkedHashMap<>();
        for (int i = 0; i < PICK_ORDER.size(); i++) ratios.put(PICK_ORDER.get(i), base[i]);
        for (String priority : c.priorities()) {
            String key = priority.toUpperCase(Locale.ROOT);
            if (ratios.containsKey(key) && ratios.get(key) > 0) ratios.put(key, ratios.get(key) * 1.25);
        }
        if ("4K".equals(c.resolution()) && ratios.get("GPU") > 0) ratios.put("GPU", ratios.get("GPU") * 1.15);
        for (String owned : ownedCategories(c)) ratios.put(owned, 0.0);
        double sum = ratios.values().stream().mapToDouble(Double::doubleValue).sum();
        if (sum > 0) ratios.replaceAll((k, v) -> v / sum);
        return ratios;
    }

    /** Chỉ nhận mã category hợp lệ (CPU, GPU, ...); bỏ qua giá trị khác như "Màn hình". */
    static List<String> ownedCategories(AiConstraints c) {
        return c.owned().stream().map(s -> s.toUpperCase(Locale.ROOT)).filter(CATEGORIES::contains).distinct().toList();
    }

    private static String categoryOf(Product p) {
        return p.getCategory().getCode().toUpperCase(Locale.ROOT);
    }

    private static String cpuVendor(Product p) {
        String socket = text(p, "socket");
        if (socket != null) return socket.toUpperCase(Locale.ROOT).startsWith("AM") ? "AMD" : "Intel";
        return p.getBrand();
    }

    private static String gpuVendor(Product p) {
        String chipset = text(p, "chipset");
        if (chipset != null) {
            String upper = chipset.toUpperCase(Locale.ROOT);
            if (upper.startsWith("RX") || upper.contains("RADEON")) return "AMD";
            if (upper.contains("RTX") || upper.contains("GTX") || upper.contains("GEFORCE")) return "NVIDIA";
        }
        return p.getBrand();
    }

    private static boolean hasIntegratedGraphics(Product cpu) {
        return Boolean.TRUE.equals(cpu.getSpecifications() == null ? null : cpu.getSpecifications().get("integratedGraphics"));
    }

    private static String text(Product p, String key) {
        if (p == null || p.getSpecifications() == null) return null;
        Object v = p.getSpecifications().get(key);
        return v == null || v.toString().isBlank() ? null : v.toString().trim();
    }

    private static Long num(Product p, String key) {
        if (p == null || p.getSpecifications() == null) return null;
        Object v = p.getSpecifications().get(key);
        if (v instanceof Number n) return n.longValue();
        try {
            return v == null ? null : Long.parseLong(v.toString().trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** a.keyA == b.keyB (không phân biệt hoa thường); thiếu một bên thì coi như khớp. */
    private static boolean same(Product a, String keyA, Product b, String keyB) {
        String va = text(a, keyA), vb = text(b, keyB);
        return va == null || vb == null || va.equalsIgnoreCase(vb);
    }

    /** a.keyA ≥ b.keyB; thiếu một bên thì coi như đạt. */
    private static boolean atLeast(Product a, String keyA, Product b, String keyB) {
        Long va = num(a, keyA), vb = num(b, keyB);
        return va == null || vb == null || va >= vb;
    }

    /** Danh sách a.listKey chứa b.key; thiếu một bên thì coi như đạt. */
    private static boolean listHas(Product a, String listKey, Product b, String key) {
        String value = text(b, key);
        if (a == null || a.getSpecifications() == null || value == null) return true;
        if (!(a.getSpecifications().get(listKey) instanceof List<?> list)) return true;
        return list.stream().anyMatch(item -> value.equalsIgnoreCase(String.valueOf(item)));
    }

    /** Ghép chuỗi; có phần dữ liệu null thì trả null để dùng câu mặc định. */
    private static String join(Object... parts) {
        StringBuilder sb = new StringBuilder();
        for (Object part : parts) {
            if (part == null) return null;
            sb.append(part);
        }
        return sb.toString();
    }

    private static String label(String cat) {
        return CATEGORY_LABEL.getOrDefault(cat, cat);
    }

    static String vnd(long amount) {
        return String.format(Locale.ROOT, "%,d", amount).replace(',', '.') + "đ";
    }
}
