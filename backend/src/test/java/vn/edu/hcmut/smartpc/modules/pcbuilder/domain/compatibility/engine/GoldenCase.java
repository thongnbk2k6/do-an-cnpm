package vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.engine;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/** Một golden scenario gồm cấu hình và các finding mà rule cần trả về. */
public record GoldenCase(
        UUID id,
        String name,
        Tag tag,
        Map<String, Object> parameters,
        List<ComponentInput> components,
        List<ExpectedFinding> expected) {

    /** Mỗi rule cần ít nhất một case cho từng tag (Phase 1, bước 6 trong plan). */
    public enum Tag {
        NORMAL, EDGE, FAILURE, MISSING_DATA
    }

    public GoldenCase {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(tag, "tag");
        components = List.copyOf(components);
        expected = List.copyOf(expected);
    }
}
