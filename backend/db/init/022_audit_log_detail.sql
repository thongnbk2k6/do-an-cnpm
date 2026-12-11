-- FR-34: audit log ghi cả thay đổi sản phẩm, danh mục, tồn kho, trạng thái đơn và tài khoản nhân viên.
-- Thêm cột detail để lưu tóm tắt thay đổi (ví dụ "giá 5.290.000 → 4.990.000", "+5 (nhập hàng)").
BEGIN;
ALTER TABLE audit_logs ADD COLUMN IF NOT EXISTS detail VARCHAR(500);
CREATE INDEX IF NOT EXISTS audit_logs_resource_idx ON audit_logs(resource_type, created_at DESC);
COMMIT;
