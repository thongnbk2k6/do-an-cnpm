-- FR-02: sổ địa chỉ của khách hàng (trang Tài khoản → Địa chỉ, chọn nhanh ở checkout).
-- Bổ sung tên gợi nhớ, người nhận, số điện thoại và địa chỉ mặc định; mỗi khách có tối đa một địa chỉ mặc định.
BEGIN;
ALTER TABLE customer_addresses ADD COLUMN IF NOT EXISTS label VARCHAR(60);
ALTER TABLE customer_addresses ADD COLUMN IF NOT EXISTS recipient_name VARCHAR(120);
ALTER TABLE customer_addresses ADD COLUMN IF NOT EXISTS phone VARCHAR(30);
ALTER TABLE customer_addresses ADD COLUMN IF NOT EXISTS is_default BOOLEAN NOT NULL DEFAULT FALSE;
CREATE UNIQUE INDEX IF NOT EXISTS customer_addresses_one_default_idx
    ON customer_addresses(customer_id) WHERE is_default;

-- Địa chỉ demo của customer@smartpc.vn thành địa chỉ mặc định, đủ thông tin người nhận.
UPDATE customer_addresses SET label = 'Nhà riêng', recipient_name = 'Demo Customer', phone = '0901234567', is_default = TRUE
WHERE id = '40000000-0000-0000-0000-000000000001' AND recipient_name IS NULL
  AND NOT EXISTS (SELECT 1 FROM customer_addresses d
                  WHERE d.customer_id = customer_addresses.customer_id AND d.is_default);
COMMIT;
