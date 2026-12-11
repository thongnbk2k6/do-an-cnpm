package com.example.backend.service;

import com.example.backend.dto.me.*;
import com.example.backend.entity.Customer;
import com.example.backend.entity.CustomerAddress;
import com.example.backend.entity.User;
import com.example.backend.repository.CustomerAddressRepository;
import com.example.backend.repository.CustomerRepository;
import com.example.backend.repository.RefreshTokenRepository;
import com.example.backend.repository.UserRepository;
import java.time.Clock;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** FR-01, FR-02: hồ sơ, đổi mật khẩu, đăng xuất mọi thiết bị và sổ địa chỉ của người đang đăng nhập. */
@Service
public class MeService {
    private static final int MAX_ADDRESSES = 10;
    private final UserRepository users;
    private final CustomerRepository customers;
    private final CustomerAddressRepository addresses;
    private final RefreshTokenRepository refreshTokens;
    private final PasswordEncoder passwords;
    private final Clock clock;

    public MeService(UserRepository users, CustomerRepository customers, CustomerAddressRepository addresses,
                     RefreshTokenRepository refreshTokens, PasswordEncoder passwords, Clock clock) {
        this.users = users; this.customers = customers; this.addresses = addresses;
        this.refreshTokens = refreshTokens; this.passwords = passwords; this.clock = clock;
    }

    @Transactional(readOnly = true)
    public MeResponse get(UUID userId) {
        return response(user(userId));
    }

    @Transactional
    public MeResponse update(UUID userId, UpdateProfileRequest request) {
        User user = user(userId);
        if (request.fullName() != null) {
            String name = request.fullName().trim();
            if (name.isEmpty()) throw bad("Họ tên không được để trống");
            user.setFullName(name);
        }
        if (request.phone() != null) {
            Customer customer = customers.findById(userId).orElseThrow(() -> bad("Chỉ khách hàng mới có số điện thoại"));
            customer.setPhone(request.phone().isBlank() ? null : request.phone().trim());
        }
        return response(user);
    }

    /** Đổi mật khẩu rồi thu hồi mọi refresh token: các thiết bị khác (và phiên hiện tại) phải đăng nhập lại. */
    @Transactional
    public void changePassword(UUID userId, ChangePasswordRequest request) {
        User user = user(userId);
        if (!passwords.matches(request.currentPassword(), user.getPasswordHash())) throw bad("Mật khẩu hiện tại không đúng");
        if (passwords.matches(request.newPassword(), user.getPasswordHash())) throw bad("Mật khẩu mới phải khác mật khẩu hiện tại");
        user.setPasswordHash(passwords.encode(request.newPassword()));
        refreshTokens.revokeAllForUser(userId, clock.instant());
    }

    @Transactional
    public void logoutEverywhere(UUID userId) {
        refreshTokens.revokeAllForUser(user(userId).getId(), clock.instant());
    }

    @Transactional(readOnly = true)
    public List<AddressResponse> addresses(UUID userId) {
        return addresses.findByCustomerId(userId).stream()
                .sorted(Comparator.comparing(CustomerAddress::isDefault).reversed().thenComparing(CustomerAddress::getLabel,
                        Comparator.nullsLast(Comparator.naturalOrder())))
                .map(AddressResponse::from).toList();
    }

    @Transactional
    public AddressResponse createAddress(UUID userId, AddressRequest r) {
        Customer customer = CartService.lockCustomer(customers, userId);
        if (blank(r.recipientName()) || blank(r.phone()) || blank(r.street()) || blank(r.ward()) || blank(r.province())) {
            throw bad("Cần nhập người nhận, số điện thoại, địa chỉ, phường/xã và tỉnh/thành");
        }
        long count = addresses.countByCustomerId(userId);
        if (count >= MAX_ADDRESSES) throw new ResponseStatusException(HttpStatus.CONFLICT, "Tối đa " + MAX_ADDRESSES + " địa chỉ");
        CustomerAddress address = new CustomerAddress(customer, r.street().trim(), r.ward().trim(), r.province().trim());
        address.update(trimOrNull(r.label()), r.recipientName().trim(), r.phone().trim(),
                r.street().trim(), r.ward().trim(), r.province().trim());
        if (count == 0 || Boolean.TRUE.equals(r.isDefault())) clearDefault(userId);
        address.setDefault(count == 0 || Boolean.TRUE.equals(r.isDefault()));
        return AddressResponse.from(addresses.save(address));
    }

    @Transactional
    public AddressResponse updateAddress(UUID userId, UUID id, AddressRequest r) {
        CartService.lockCustomer(customers, userId);
        CustomerAddress a = owned(userId, id);
        a.update(r.label() == null ? a.getLabel() : trimOrNull(r.label()),
                keep(r.recipientName(), a.getRecipientName()), keep(r.phone(), a.getPhone()),
                keep(r.street(), a.getStreet()), keep(r.ward(), a.getWard()), keep(r.province(), a.getProvince()));
        if (Boolean.TRUE.equals(r.isDefault()) && !a.isDefault()) {
            clearDefault(userId);
            a.setDefault(true);
        }
        return AddressResponse.from(a);
    }

    /** Xóa địa chỉ mặc định thì địa chỉ còn lại đầu tiên thành mặc định. */
    @Transactional
    public void deleteAddress(UUID userId, UUID id) {
        CartService.lockCustomer(customers, userId);
        CustomerAddress a = owned(userId, id);
        boolean wasDefault = a.isDefault();
        addresses.delete(a);
        addresses.flush();
        if (wasDefault) addresses.findByCustomerId(userId).stream().findFirst().ifPresent(next -> next.setDefault(true));
    }

    private void clearDefault(UUID userId) {
        addresses.findByCustomerId(userId).forEach(a -> a.setDefault(false));
        addresses.flush();   // index "một mặc định / khách" được kiểm tra theo từng câu lệnh
    }

    private CustomerAddress owned(UUID userId, UUID id) {
        return addresses.findByIdAndCustomerId(id, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy địa chỉ"));
    }

    private User user(UUID userId) {
        return users.findById(userId).orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Tài khoản không tồn tại"));
    }

    private MeResponse response(User user) {
        String phone = customers.findById(user.getId()).map(Customer::getPhone).orElse(null);
        return new MeResponse(user.getId(), user.getFullName(), user.getEmail(), user.getRole(), phone);
    }

    private static String keep(String value, String current) {
        if (value == null) return current;
        if (value.isBlank()) throw bad("Thông tin địa chỉ không được để trống");
        return value.trim();
    }
    private static String trimOrNull(String s) { return s == null || s.isBlank() ? null : s.trim(); }
    private static boolean blank(String s) { return s == null || s.isBlank(); }
    private static ResponseStatusException bad(String message) { return new ResponseStatusException(HttpStatus.BAD_REQUEST, message); }
}
