-- Tài khoản nhân viên demo: staff@smartpc.vn / Staff@123 -> STAFF (BCrypt cost 10).
-- Chỉ có 3 quyền mặc định (giống nhân viên do Owner tạo), không có FLASH_SALE_MANAGE / CRM_MARKETING,
-- để demo việc menu Flash sale, CRM, Báo cáo, Người dùng và Audit log bị ẩn với staff.
-- Idempotent: staff/quyền lấy id theo email, nên chạy được cả khi tài khoản đã được tạo tay qua giao diện.
BEGIN;

INSERT INTO users (id, email, full_name, password_hash, role) VALUES
  ('5a7f0000-0000-4000-8000-000000000001', 'staff@smartpc.vn', 'Demo Staff',
   '$2a$10$TV194V44K84OrXVni.HObe1jYkuSaIYOrDNqf5ZBV1hssc.Pr3I3i', 'STAFF')
ON CONFLICT (email) DO NOTHING;

INSERT INTO staff (user_id, role)
SELECT id, 'STAFF' FROM users WHERE email = 'staff@smartpc.vn' AND role = 'STAFF'
ON CONFLICT (user_id) DO NOTHING;

INSERT INTO staff_permissions (staff_id, permission)
SELECT s.user_id, p.permission
FROM staff s JOIN users u ON u.id = s.user_id
CROSS JOIN (VALUES ('PRODUCT_MANAGE'), ('INVENTORY_MANAGE'), ('ORDER_MANAGE')) AS p(permission)
WHERE u.email = 'staff@smartpc.vn'
ON CONFLICT DO NOTHING;

COMMIT;
