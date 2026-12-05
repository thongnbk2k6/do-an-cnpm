-- CRM: quyền CRM_MARKETING (xem dữ liệu quan tâm của khách, duyệt và gửi email marketing).
-- Mọi tài khoản OWNER mặc định có quyền này; STAFF được cấp riêng khi cần.
-- Viết để chạy lại nhiều lần không lỗi (áp tay vào database đang có dữ liệu).
INSERT INTO staff_permissions (staff_id, permission)
SELECT user_id, 'CRM_MARKETING' FROM staff WHERE role = 'OWNER'
ON CONFLICT DO NOTHING;
