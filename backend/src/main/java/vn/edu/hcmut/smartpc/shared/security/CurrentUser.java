package vn.edu.hcmut.smartpc.shared.security;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.security.oauth2.jwt.Jwt;

/**
 * Người đang đăng nhập, đọc từ access token. Dùng chung cho mọi module, không cần gọi identity:
 * <pre>
 * {@code @GetMapping("/builds")}
 * List<BuildResponse> myBuilds({@code @AuthenticationPrincipal} Jwt jwt) {
 *     UUID customerId = CurrentUser.from(jwt).id();
 * }
 * </pre>
 * Luôn lấy id từ token, không nhận id người dùng từ request body/URL (kiểm tra ownership, NFR-12).
 */
public record CurrentUser(UUID id, Set<String> roles) {
    public static final String ROLES_CLAIM = "roles";

    public static CurrentUser from(Jwt jwt) {
        List<String> roles = jwt.getClaimAsStringList(ROLES_CLAIM);
        return new CurrentUser(UUID.fromString(jwt.getSubject()), roles == null ? Set.of() : Set.copyOf(roles));
    }

    /** Ví dụ {@code hasRole("STAFF")}. */
    public boolean hasRole(String role) {
        return roles.contains(role);
    }
}
