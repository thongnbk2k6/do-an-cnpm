-- Chỉ dùng trong integration test để xác nhận startup validator phát hiện cấu hình rule bắt buộc bị thiếu.
DELETE FROM compatibility_rule
WHERE rule_code = 'GPU_LENGTH';
