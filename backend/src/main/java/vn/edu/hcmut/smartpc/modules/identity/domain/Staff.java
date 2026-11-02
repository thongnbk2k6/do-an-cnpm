package vn.edu.hcmut.smartpc.modules.identity.domain;

import java.util.Set;
import java.util.UUID;

/** Nhân viên cửa hàng; Owner cũng là Staff với role OWNER. */
public class Staff extends User {
    private final Set<String> permissions;

    public Staff(UUID id, String email, String fullName, String passwordHash, Role role, boolean active,
                 Set<String> permissions) {
        super(id, email, fullName, passwordHash, role, active);
        if (role == Role.CUSTOMER) {
            throw new IllegalArgumentException("Staff role must be STAFF or OWNER");
        }
        this.permissions = Set.copyOf(permissions);
    }

    public boolean hasPermission(String permission) {
        return getRole() == Role.OWNER || permissions.contains(permission);
    }

    public Set<String> getPermissions() { return permissions; }
}
