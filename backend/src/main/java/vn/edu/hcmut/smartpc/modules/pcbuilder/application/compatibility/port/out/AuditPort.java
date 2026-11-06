package vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.port.out;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** Port ghi audit cho thay đổi rule (FR-34, plan §0.2). Adapter ở adapter.out.gateway. */
public interface AuditPort {

    record AuditEntry(UUID actorId, String action, String target, String detail, Instant occurredAt) {

        public AuditEntry {
            Objects.requireNonNull(actorId, "actorId");
            Objects.requireNonNull(action, "action");
            Objects.requireNonNull(target, "target");
            Objects.requireNonNull(occurredAt, "occurredAt");
        }
    }

    void append(AuditEntry entry);
}
