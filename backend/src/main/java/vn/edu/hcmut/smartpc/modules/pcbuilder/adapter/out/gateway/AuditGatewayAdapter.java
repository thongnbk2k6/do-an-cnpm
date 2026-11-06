package vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.out.gateway;

import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.port.out.AuditPort;

/**
 * Adapter ghi vết audit ra logger chuyên dụng cho quản trị rule (FR-34).
 */
@Component
public class AuditGatewayAdapter implements AuditPort {

    private static final Logger AUDIT = LoggerFactory.getLogger("AUDIT");

    @Override
    public void append(AuditEntry entry) {
        Objects.requireNonNull(entry, "entry");
        AUDIT.info("action={} actor={} target={} at={} detail={}", entry.action(), entry.actorId(),
                entry.target(), entry.occurredAt(), entry.detail());
    }
}
