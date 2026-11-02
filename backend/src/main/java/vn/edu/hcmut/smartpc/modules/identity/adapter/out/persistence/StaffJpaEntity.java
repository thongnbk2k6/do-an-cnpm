package vn.edu.hcmut.smartpc.modules.identity.adapter.out.persistence;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;
import java.util.HashSet;
import java.util.Set;
import vn.edu.hcmut.smartpc.modules.identity.domain.Staff;

/** Sprint 1 chỉ đọc staff (tạo bằng seed); API tạo staff là API-75. */
@Entity
@Table(name = "staff")
@PrimaryKeyJoinColumn(name = "user_id")
class StaffJpaEntity extends UserJpaEntity {
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "staff_permission", joinColumns = @JoinColumn(name = "staff_id"))
    @Column(name = "permission", length = 40)
    private Set<String> permissions = new HashSet<>();

    protected StaffJpaEntity() { }

    @Override
    Staff toDomain() {
        return new Staff(id, email, fullName, passwordHash, role, active, permissions);
    }
}
