-- Flash sale: chiến dịch đặt giá sale + giao diện cho một khoảng thời gian, hết giờ tự về bình thường.
-- Giá sale được tính lúc có request (không sửa products.price), nên không cần job hoàn tác.
-- Số suất đã bán là thuộc tính suy diễn: đếm order_items gắn flash_sale_item_id (bỏ đơn đã hủy và đơn
-- SePay quá hạn giữ chỗ), giống cách tính hàng đang giữ trong InventoryService.
-- Viết để chạy lại nhiều lần không lỗi (áp tay vào database đang có dữ liệu).

-- status: DRAFT (nháp, khách không thấy) | PUBLISHED (đã công bố) | CANCELLED.
-- "Sắp diễn ra / đang diễn ra / đã kết thúc" suy ra từ starts_at, ends_at, không lưu.
CREATE TABLE IF NOT EXISTS flash_sales (
    id               UUID PRIMARY KEY,
    name             VARCHAR(120) NOT NULL,
    starts_at        TIMESTAMPTZ  NOT NULL,
    ends_at          TIMESTAMPTZ  NOT NULL,
    status           VARCHAR(20)  NOT NULL DEFAULT 'DRAFT',
    -- Thiết lập giao diện trong thời gian sale
    badge_text       VARCHAR(40),
    banner_title     VARCHAR(160),
    banner_subtitle  VARCHAR(300),
    banner_image_url VARCHAR(2048),
    theme_color      VARCHAR(7),
    created_by       UUID REFERENCES staff(user_id) ON DELETE SET NULL,
    created_at       TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at       TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT flash_sales_time_chk   CHECK (ends_at > starts_at),
    CONSTRAINT flash_sales_status_chk CHECK (status IN ('DRAFT', 'PUBLISHED', 'CANCELLED')),
    CONSTRAINT flash_sales_color_chk  CHECK (theme_color IS NULL OR theme_color ~ '^#[0-9A-Fa-f]{6}$')
);

-- Tại một thời điểm chỉ có tối đa 1 chiến dịch đã công bố: các chiến dịch PUBLISHED không được chồng giờ.
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'flash_sales_no_overlap') THEN
        ALTER TABLE flash_sales ADD CONSTRAINT flash_sales_no_overlap
            EXCLUDE USING gist (tstzrange(starts_at, ends_at, '[)') WITH &&) WHERE (status = 'PUBLISHED');
    END IF;
END $$;

CREATE TABLE IF NOT EXISTS flash_sale_items (
    id                 UUID PRIMARY KEY,
    flash_sale_id      UUID    NOT NULL REFERENCES flash_sales(id) ON DELETE CASCADE,
    product_id         UUID    NOT NULL REFERENCES products(id),
    sale_price         BIGINT  NOT NULL,
    quota              INTEGER NOT NULL,
    per_customer_limit INTEGER NOT NULL DEFAULT 1,
    CONSTRAINT flash_sale_items_product_uq UNIQUE (flash_sale_id, product_id),
    CONSTRAINT flash_sale_items_price_chk  CHECK (sale_price >= 0),
    CONSTRAINT flash_sale_items_quota_chk  CHECK (quota > 0),
    CONSTRAINT flash_sale_items_limit_chk  CHECK (per_customer_limit > 0 AND per_customer_limit <= quota)
);
CREATE INDEX IF NOT EXISTS flash_sale_items_product_idx ON flash_sale_items (product_id);

-- Dòng đơn mua bằng giá sale ghi lại suất sale đã dùng (NULL = giá thường).
ALTER TABLE order_items ADD COLUMN IF NOT EXISTS flash_sale_item_id UUID REFERENCES flash_sale_items(id);
CREATE INDEX IF NOT EXISTS order_items_flash_sale_item_idx ON order_items (flash_sale_item_id)
    WHERE flash_sale_item_id IS NOT NULL;

-- Quyền quản lý flash sale: OWNER có sẵn, STAFF được cấp riêng.
INSERT INTO staff_permissions (staff_id, permission)
SELECT user_id, 'FLASH_SALE_MANAGE' FROM staff WHERE role = 'OWNER'
ON CONFLICT DO NOTHING;

-- Dữ liệu demo: một chiến dịch đang diễn ra 30 ngày kể từ lúc khởi tạo database.
-- Bỏ qua nếu đã có chiến dịch công bố chồng giờ (tránh vi phạm flash_sales_no_overlap).
INSERT INTO flash_sales (id, name, starts_at, ends_at, status, badge_text, banner_title, banner_subtitle, theme_color)
SELECT '30000000-0000-0000-0000-000000000001', 'Flash sale cuối năm',
       now() - interval '1 hour', now() + interval '30 days', 'PUBLISHED',
       'FLASH SALE', 'Flash sale cuối năm – giảm đến 29%', 'Số lượng có hạn, mỗi khách 1 sản phẩm', '#E53935'
WHERE NOT EXISTS (SELECT 1 FROM flash_sales WHERE id = '30000000-0000-0000-0000-000000000001')
  AND NOT EXISTS (SELECT 1 FROM flash_sales WHERE status = 'PUBLISHED'
                  AND tstzrange(starts_at, ends_at, '[)') && tstzrange(now() - interval '1 hour', now() + interval '30 days', '[)'));

INSERT INTO flash_sale_items (id, flash_sale_id, product_id, sale_price, quota, per_customer_limit)
SELECT v.id::uuid, '30000000-0000-0000-0000-000000000001', v.product_id::uuid, v.sale_price, v.quota, 1
FROM (VALUES
    ('30000000-0000-0000-0000-000000000101', '10000000-0000-0000-0000-000000000003', 3990000, 10), -- Ryzen 5 7600 (4.990.000)
    ('30000000-0000-0000-0000-000000000102', '10000000-0000-0000-0000-000000000031', 6790000, 8),  -- RTX 4060 (7.990.000)
    ('30000000-0000-0000-0000-000000000103', '10000000-0000-0000-0000-000000000203', 4990000, 6),  -- ASUS VG27AQ3A (5.990.000)
    ('30000000-0000-0000-0000-000000000104', '10000000-0000-0000-0000-000000000212',  990000, 15), -- AKKO 3087 (1.290.000)
    ('30000000-0000-0000-0000-000000000105', '10000000-0000-0000-0000-000000000071',  490000, 20)  -- Deepcool AK400 (690.000)
) AS v(id, product_id, sale_price, quota)
WHERE EXISTS (SELECT 1 FROM flash_sales WHERE id = '30000000-0000-0000-0000-000000000001')
  AND EXISTS (SELECT 1 FROM products WHERE id = v.product_id::uuid)
ON CONFLICT DO NOTHING;
