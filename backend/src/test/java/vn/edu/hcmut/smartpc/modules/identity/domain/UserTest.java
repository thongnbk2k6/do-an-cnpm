package vn.edu.hcmut.smartpc.modules.identity.domain;

import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;

class UserTest {
    @Test void registerCreatesActiveCustomerWithNormalizedEmail() {
        Customer customer = Customer.register(" An.Nguyen@Example.COM ", " Nguyễn An ", "hash", " 0901234567 ");

        assertThat(customer.getId()).isNotNull();
        assertThat(customer.getEmail()).isEqualTo("an.nguyen@example.com");
        assertThat(customer.getFullName()).isEqualTo("Nguyễn An");
        assertThat(customer.getPhone()).isEqualTo("0901234567");
        assertThat(customer.getRole()).isEqualTo(Role.CUSTOMER);
        assertThat(customer.canSignIn()).isTrue();
    }

    @Test void blankPhoneIsStoredAsNull() {
        assertThat(Customer.register("a@example.com", "An", "hash", "  ").getPhone()).isNull();
    }

    @Test void blankRequiredFieldsAreRejected() {
        assertThatIllegalArgumentException().isThrownBy(() -> Customer.register(" ", "An", "hash", null));
        assertThatIllegalArgumentException().isThrownBy(() -> Customer.register("a@example.com", " ", "hash", null));
        assertThatIllegalArgumentException().isThrownBy(() -> Customer.register("a@example.com", "An", "", null));
    }

    @Test void inactiveUserCannotSignIn() {
        Customer customer = new Customer(UUID.randomUUID(), "a@example.com", "An", "hash", false, null);
        assertThat(customer.canSignIn()).isFalse();
    }

    @Test void changePasswordHashAndUpdateProfile() {
        Customer customer = Customer.register("a@example.com", "An", "old-hash", null);
        customer.changePasswordHash("new-hash");
        customer.updateProfile("Nguyễn Văn An");

        assertThat(customer.getPasswordHash()).isEqualTo("new-hash");
        assertThat(customer.getFullName()).isEqualTo("Nguyễn Văn An");
    }

    @Test void staffCannotHaveCustomerRole() {
        assertThatIllegalArgumentException().isThrownBy(() -> new Staff(
                UUID.randomUUID(), "s@example.com", "Staff", "hash", Role.CUSTOMER, true, Set.of()));
    }

    @Test void ownerHasEveryPermissionWhileStaffOnlyHasAssignedOnes() {
        Staff staff = new Staff(UUID.randomUUID(), "s@example.com", "Staff", "hash", Role.STAFF, true,
                Set.of("ORDER_MANAGE"));
        Staff owner = new Staff(UUID.randomUUID(), "o@example.com", "Owner", "hash", Role.OWNER, true, Set.of());

        assertThat(staff.hasPermission("ORDER_MANAGE")).isTrue();
        assertThat(staff.hasPermission("REPORT_VIEW")).isFalse();
        assertThat(owner.hasPermission("REPORT_VIEW")).isTrue();
    }
}
