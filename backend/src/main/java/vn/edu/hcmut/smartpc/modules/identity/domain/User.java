package vn.edu.hcmut.smartpc.modules.identity.domain;

import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

/** Dữ liệu tài khoản chung của Customer và Staff (class diagram 2.4.1). */
public abstract class User {
    private final UUID id;
    private final String email;
    private String fullName;
    private String passwordHash;
    private final Role role;
    private boolean active;

    protected User(UUID id, String email, String fullName, String passwordHash, Role role, boolean active) {
        this.id = Objects.requireNonNull(id, "id");
        this.email = normalizeEmail(email);
        this.fullName = requireText(fullName, "fullName");
        this.passwordHash = requireText(passwordHash, "passwordHash");
        this.role = Objects.requireNonNull(role, "role");
        this.active = active;
    }

    /** Email luôn lưu dạng trim + chữ thường để so trùng không phân biệt hoa thường. */
    public static String normalizeEmail(String email) {
        return requireText(email, "email").trim().toLowerCase(Locale.ROOT);
    }

    public void changePasswordHash(String newPasswordHash) {
        this.passwordHash = requireText(newPasswordHash, "passwordHash");
    }

    public void updateProfile(String fullName) {
        this.fullName = requireText(fullName, "fullName");
    }

    public boolean canSignIn() {
        return active;
    }

    public UUID getId() { return id; }
    public String getEmail() { return email; }
    public String getFullName() { return fullName; }
    public String getPasswordHash() { return passwordHash; }
    public Role getRole() { return role; }
    public boolean isActive() { return active; }

    static String requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
        return value.trim();
    }
}
