package vn.edu.hcmut.smartpc.modules.identity.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.Table;
import java.util.UUID;
import vn.edu.hcmut.smartpc.modules.identity.domain.Role;
import vn.edu.hcmut.smartpc.modules.identity.domain.User;

/** Class-table inheritance (3.1.4): users + customer/staff dùng chung khóa chính. */
@Entity
@Table(name = "users")
@Inheritance(strategy = InheritanceType.JOINED)
abstract class UserJpaEntity {
    @Id
    protected UUID id;
    @Column(nullable = false)
    protected String email;
    @Column(name = "full_name", nullable = false, length = 100)
    protected String fullName;
    @Column(name = "password_hash", nullable = false)
    protected String passwordHash;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 10)
    protected Role role;
    @Column(name = "is_active", nullable = false)
    protected boolean active;

    protected UserJpaEntity() { }

    protected UserJpaEntity(User user) {
        id = user.getId();
        email = user.getEmail();
        fullName = user.getFullName();
        passwordHash = user.getPasswordHash();
        role = user.getRole();
        active = user.isActive();
    }

    abstract User toDomain();
}
