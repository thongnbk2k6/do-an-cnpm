package vn.edu.hcmut.smartpc.modules.identity.domain;

import java.util.UUID;

public class Customer extends User {
    private String phone;

    /** Dùng khi đọc lại từ DB. */
    public Customer(UUID id, String email, String fullName, String passwordHash, boolean active, String phone) {
        super(id, email, fullName, passwordHash, Role.CUSTOMER, active);
        this.phone = blankToNull(phone);
    }

    /** Đăng ký công khai (API-01): luôn là CUSTOMER đang hoạt động, client không chọn được role. */
    public static Customer register(String email, String fullName, String passwordHash, String phone) {
        return new Customer(UUID.randomUUID(), email, fullName, passwordHash, true, phone);
    }

    public String getPhone() { return phone; }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
