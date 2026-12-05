-- CRM giai đoạn 3: điểm quan tâm theo từng khách + hồ sơ CRM (vòng đời khách hàng).
-- Viết để chạy lại nhiều lần không lỗi (áp tay vào database đang có dữ liệu).

-- Điểm quan tâm của một khách với một sản phẩm. Cộng khi có event, giảm ×0.9 mỗi đêm (CrmNightlyJob).
CREATE TABLE IF NOT EXISTS customer_product_interest (
    customer_id   UUID          NOT NULL REFERENCES customers(user_id) ON DELETE CASCADE,
    product_id    UUID          NOT NULL REFERENCES products(id) ON DELETE CASCADE,
    score         NUMERIC(10,2) NOT NULL DEFAULT 0,
    last_event_at TIMESTAMPTZ   NOT NULL,
    updated_at    TIMESTAMPTZ   NOT NULL DEFAULT now(),
    PRIMARY KEY (customer_id, product_id),
    CONSTRAINT customer_product_interest_score_chk CHECK (score >= 0)
);

-- "Những khách nào quan tâm sản phẩm X nhiều nhất" (giai đoạn 5: email gợi ý).
CREATE INDEX IF NOT EXISTS customer_product_interest_product_idx
    ON customer_product_interest (product_id, score DESC);

-- Hồ sơ CRM, 1-1 với customers. Lead không phải bảng riêng mà là một giai đoạn của khách.
CREATE TABLE IF NOT EXISTS crm_profiles (
    customer_id         UUID PRIMARY KEY REFERENCES customers(user_id) ON DELETE CASCADE,
    lifecycle_stage     VARCHAR(20) NOT NULL DEFAULT 'LEAD',
    marketing_opt_in    BOOLEAN     NOT NULL DEFAULT false,
    marketing_opt_in_at TIMESTAMPTZ,
    assigned_staff_id   UUID REFERENCES staff(user_id) ON DELETE SET NULL,
    order_count         INT         NOT NULL DEFAULT 0,
    last_order_at       TIMESTAMPTZ,
    last_activity_at    TIMESTAMPTZ,
    stage_changed_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT crm_profiles_stage_chk
        CHECK (lifecycle_stage IN ('LEAD', 'ENGAGED', 'CUSTOMER', 'REPEAT', 'AT_RISK')),
    CONSTRAINT crm_profiles_order_count_chk CHECK (order_count >= 0)
);

CREATE INDEX IF NOT EXISTS crm_profiles_stage_idx ON crm_profiles (lifecycle_stage);
CREATE INDEX IF NOT EXISTS crm_profiles_assignee_idx ON crm_profiles (assigned_staff_id);

-- Tạo hồ sơ cho mọi khách đã có; giai đoạn chính xác do CrmNightlyJob / nút "Cập nhật ngay" tính lại.
INSERT INTO crm_profiles (customer_id)
SELECT user_id FROM customers
ON CONFLICT DO NOTHING;
