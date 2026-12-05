package com.example.backend.entity;

import jakarta.persistence.*;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

/** Subtype Staff của User; gồm cả STAFF và OWNER. Thuộc tính đa trị permissions lưu ở staff_permissions. */
@Entity
@Table(name = "staff")
public class Staff {
    @Id
    @Column(name = "user_id")
    private UUID id;

    @MapsId
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id")
    private User user;

    /** STAFF hoặc OWNER, khớp users.role qua khóa ngoại (user_id, role). */
    @Column(nullable = false, updatable = false, length = 20)
    private String role;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "staff_permissions", joinColumns = @JoinColumn(name = "staff_id"))
    @Column(name = "permission", nullable = false, length = 60)
    private Set<String> permissions = new LinkedHashSet<>();

    protected Staff() {}

    public Staff(User user, Set<String> permissions) {
        if (user.getRole() != Role.STAFF && user.getRole() != Role.OWNER) {
            throw new IllegalArgumentException("User is not staff");
        }
        this.user = user;
        this.role = user.getRole().name();
        this.permissions.addAll(permissions);
    }

    public UUID getId() { return id; }
    public User getUser() { return user; }
    /** STAFF hoặc OWNER. */
    public String getRole() { return role; }
    public Set<String> getPermissions() { return Set.copyOf(permissions); }
    public void grant(String permission) { permissions.add(permission); }
    public void revoke(String permission) { permissions.remove(permission); }
}
