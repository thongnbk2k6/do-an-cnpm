\set ON_ERROR_STOP on
BEGIN;
DO $$
BEGIN
    IF current_database() <> 'flash_sale_k6' THEN
        RAISE EXCEPTION 'Seed P6 chỉ chạy trong database flash_sale_k6';
    END IF;
END $$;

-- Chiến dịch demo của volume thử được tạo bởi 018 và trùng giờ với bài đo.
UPDATE flash_sales SET status = 'CANCELLED'
WHERE id = '30000000-0000-0000-0000-000000000001';

INSERT INTO categories (id, code, name)
VALUES ('60000000-0000-0000-0000-000000000001', 'K6', 'Danh mục thử tải');
INSERT INTO products (id, category_id, sku, name, brand, price, stock_quantity)
VALUES ('60000000-0000-0000-0000-000000000002', '60000000-0000-0000-0000-000000000001',
        'K6-FLASH', 'Sản phẩm thử tải', 'k6', 200000, :customers);
INSERT INTO flash_sales (id, name, starts_at, ends_at, status)
VALUES ('60000000-0000-0000-0000-000000000003', 'Thử tải k6',
        now() - interval '1 minute', now() + interval '2 hours', 'PUBLISHED');
INSERT INTO flash_sale_items (id, flash_sale_id, product_id, sale_price, quota, per_customer_limit)
VALUES ('60000000-0000-0000-0000-000000000004', '60000000-0000-0000-0000-000000000003',
        '60000000-0000-0000-0000-000000000002', 100000, 20, 1);

CREATE EXTENSION IF NOT EXISTS pgcrypto;
WITH password AS MATERIALIZED (SELECT crypt('FlashK6-test', gen_salt('bf', 10)) AS hash),
new_users AS (
    INSERT INTO users (id, email, full_name, password_hash, role)
    SELECT gen_random_uuid(), format('p6-%s@example.invalid', n), format('Khách k6 %s', n),
           password.hash, 'CUSTOMER'
    FROM generate_series(1, :customers) n CROSS JOIN password
    RETURNING id
)
INSERT INTO customers (user_id) SELECT id FROM new_users;
COMMIT;
