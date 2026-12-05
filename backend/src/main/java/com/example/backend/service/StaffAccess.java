package com.example.backend.service;

import com.example.backend.entity.Staff;
import com.example.backend.repository.StaffRepository;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * Kiểm tra quyền chi tiết (bảng staff_permissions), bổ sung cho phân quyền theo role trong SecurityConfig.
 * SecurityConfig chỉ biết STAFF/OWNER; class này kiểm tra từng quyền như CRM_MARKETING.
 */
@Service
public class StaffAccess {
    private final StaffRepository staffMembers;

    public StaffAccess(StaffRepository staffMembers) {
        this.staffMembers = staffMembers;
    }

    /** Nhân viên đang thao tác; đọc sẵn trong transaction để controller không đụng quan hệ lazy. */
    public record StaffIdentity(UUID id, String fullName, String email) {}

    /** Có quyền hay không, không ném lỗi (dùng để frontend ẩn/hiện menu). */
    @Transactional(readOnly = true)
    public boolean has(UUID staffId, String permission) {
        return staffId != null && staffMembers.findById(staffId)
                .map(s -> s.getPermissions().contains(permission))
                .orElse(false);
    }

    /** Trả về nhân viên nếu có quyền; không phải nhân viên hoặc thiếu quyền → 403. */
    @Transactional(readOnly = true)
    public StaffIdentity require(UUID staffId, String permission) {
        Staff staff = staffMembers.findById(staffId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "Không phải tài khoản nhân viên"));
        if (!staff.getPermissions().contains(permission)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Thiếu quyền " + permission);
        }
        return new StaffIdentity(staff.getId(), staff.getUser().getFullName(), staff.getUser().getEmail());
    }
}
