package vn.edu.hcmut.smartpc.modules.identity.application.port.out;

import java.util.Optional;
import java.util.UUID;
import vn.edu.hcmut.smartpc.modules.identity.domain.Customer;
import vn.edu.hcmut.smartpc.modules.identity.domain.User;

public interface UserRepository {
    Optional<User> findById(UUID id);

    /** Không phân biệt hoa thường; email được chuẩn hóa bên trong. */
    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    /** Thêm tài khoản khách hàng mới; ném EmailAlreadyUsedException nếu email đã tồn tại. */
    void add(Customer customer);
}
