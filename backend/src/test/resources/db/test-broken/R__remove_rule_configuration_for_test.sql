-- Chỉ dùng trong integration test để xác nhận startup validator phát hiện cấu hình rule bắt buộc bị thiếu.
-- Repeatable migration chạy sau các migration có phiên bản và tránh trùng phiên bản với schema chính.
DELETE FROM compatibility_rule
WHERE rule_code = 'GPU_LENGTH';
