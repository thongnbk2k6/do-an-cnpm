package vn.edu.hcmut.smartpc.modules.identity.adapter.out.persistence;

import jakarta.persistence.EntityManager;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import vn.edu.hcmut.smartpc.TestcontainersConfiguration;
import vn.edu.hcmut.smartpc.modules.identity.domain.Customer;
import vn.edu.hcmut.smartpc.modules.identity.domain.EmailAlreadyUsedException;
import vn.edu.hcmut.smartpc.modules.identity.domain.RefreshToken;
import vn.edu.hcmut.smartpc.modules.identity.domain.Role;
import vn.edu.hcmut.smartpc.modules.identity.domain.Staff;
import static org.assertj.core.api.Assertions.*;

/** Chạy trên Postgres thật (Testcontainers) với schema do Flyway V1 tạo; cần Docker. */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({TestcontainersConfiguration.class, UserPersistenceAdapter.class, RefreshTokenPersistenceAdapter.class})
class IdentityPersistenceTest {
    @Autowired UserPersistenceAdapter users;
    @Autowired RefreshTokenPersistenceAdapter refreshTokens;
    @Autowired EntityManager entityManager;

    @Test void addedCustomerCanBeFoundByEmailIgnoringCaseAndById() {
        Customer customer = Customer.register("an@example.com", "Nguyễn An", "hash", "0901234567");
        users.add(customer);
        entityManager.clear();

        var byEmail = users.findByEmail("AN@Example.com").orElseThrow();
        assertThat(byEmail).isInstanceOf(Customer.class);
        assertThat(byEmail.getId()).isEqualTo(customer.getId());
        assertThat(((Customer) byEmail).getPhone()).isEqualTo("0901234567");
        assertThat(byEmail.getRole()).isEqualTo(Role.CUSTOMER);
        assertThat(byEmail.isActive()).isTrue();

        assertThat(users.findById(customer.getId())).isPresent();
        assertThat(users.existsByEmail(" an@EXAMPLE.com ")).isTrue();
        assertThat(users.existsByEmail("other@example.com")).isFalse();
    }

    @Test void addingDuplicateEmailThrowsEmailAlreadyUsed() {
        users.add(Customer.register("dup@example.com", "A", "hash", null));

        assertThatExceptionOfType(EmailAlreadyUsedException.class).isThrownBy(() ->
                users.add(Customer.register("DUP@example.com", "B", "hash", null)));
    }

    @Test void staffRowsAreReadAsStaffWithPermissions() {
        UUID id = UUID.randomUUID();
        entityManager.createNativeQuery("""
                INSERT INTO users (id, email, full_name, password_hash, role) VALUES (?1, 'staff@example.com', 'Staff', 'hash', 'STAFF');
                INSERT INTO staff (user_id) VALUES (?1);
                INSERT INTO staff_permission (staff_id, permission) VALUES (?1, 'ORDER_MANAGE');
                """).setParameter(1, id).executeUpdate();
        entityManager.clear();

        var staff = users.findById(id).orElseThrow();
        assertThat(staff).isInstanceOf(Staff.class);
        assertThat(((Staff) staff).hasPermission("ORDER_MANAGE")).isTrue();
    }

    @Test void refreshTokenIsSavedFoundByHashAndRevokeIsPersisted() {
        Customer customer = Customer.register("token@example.com", "An", "hash", null);
        users.add(customer);
        Instant now = Instant.now().truncatedTo(ChronoUnit.MICROS);
        RefreshToken token = RefreshToken.issue(customer.getId(), "a".repeat(64), now, Duration.ofDays(7));
        refreshTokens.save(token);
        entityManager.flush();
        entityManager.clear();

        RefreshToken found = refreshTokens.findByTokenHash("a".repeat(64)).orElseThrow();
        assertThat(found.getUserId()).isEqualTo(customer.getId());
        assertThat(found.getExpiresAt()).isEqualTo(now.plus(Duration.ofDays(7)));
        assertThat(found.isUsable(now)).isTrue();

        found.revoke(now.plusSeconds(1));
        refreshTokens.save(found);
        entityManager.flush();
        entityManager.clear();

        assertThat(refreshTokens.findByTokenHash("a".repeat(64)).orElseThrow().isUsable(now.plusSeconds(2))).isFalse();
        assertThat(refreshTokens.findByTokenHash("b".repeat(64))).isEmpty();
    }
}
