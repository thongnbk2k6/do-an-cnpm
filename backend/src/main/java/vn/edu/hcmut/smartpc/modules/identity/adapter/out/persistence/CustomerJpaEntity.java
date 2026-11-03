package vn.edu.hcmut.smartpc.modules.identity.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;
import vn.edu.hcmut.smartpc.modules.identity.domain.Customer;

@Entity
@Table(name = "customer")
@PrimaryKeyJoinColumn(name = "user_id")
class CustomerJpaEntity extends UserJpaEntity {
    @Column(length = 20)
    private String phone;

    protected CustomerJpaEntity() { }

    CustomerJpaEntity(Customer customer) {
        super(customer);
        phone = customer.getPhone();
    }

    @Override
    Customer toDomain() {
        return new Customer(id, email, fullName, passwordHash, active, phone);
    }
}
