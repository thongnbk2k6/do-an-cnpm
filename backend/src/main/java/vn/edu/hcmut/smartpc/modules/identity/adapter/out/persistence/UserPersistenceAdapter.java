package vn.edu.hcmut.smartpc.modules.identity.adapter.out.persistence;

import java.util.Optional;
import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;
import vn.edu.hcmut.smartpc.modules.identity.application.port.out.UserRepository;
import vn.edu.hcmut.smartpc.modules.identity.domain.Customer;
import vn.edu.hcmut.smartpc.modules.identity.domain.EmailAlreadyUsedException;
import vn.edu.hcmut.smartpc.modules.identity.domain.User;

@Component
class UserPersistenceAdapter implements UserRepository {
    private final SpringDataUserRepository repository;

    UserPersistenceAdapter(SpringDataUserRepository repository) {
        this.repository = repository;
    }

    @Override
    public Optional<User> findById(UUID id) {
        return repository.findById(id).map(UserJpaEntity::toDomain);
    }

    @Override
    public Optional<User> findByEmail(String email) {
        return repository.findByEmail(User.normalizeEmail(email)).map(UserJpaEntity::toDomain);
    }

    @Override
    public boolean existsByEmail(String email) {
        return repository.existsByEmail(User.normalizeEmail(email));
    }

    @Override
    public void add(Customer customer) {
        try {
            // Flush ngay để lỗi trùng email (hai request đăng ký cùng lúc) nổ ra tại đây.
            repository.saveAndFlush(new CustomerJpaEntity(customer));
        } catch (DataIntegrityViolationException exception) {
            if (violates(exception, "uq_users_email")) {
                throw new EmailAlreadyUsedException();
            }
            throw exception;
        }
    }

    private static boolean violates(DataIntegrityViolationException exception, String constraint) {
        String message = exception.getMostSpecificCause().getMessage();
        return message != null && message.contains(constraint);
    }
}
