-- CRM giai đoạn 2: ghi nhận hành vi của khách với từng sản phẩm (tracking).
-- Chỉ ghi khi khách đã đồng ý ở banner cookie. anonymous_id luôn có (id ngẫu nhiên trong localStorage);
-- customer_id có khi khách đã đăng nhập, hoặc được gắn lại khi khách đăng nhập sau (gộp lịch sử ẩn danh).
-- Viết để chạy lại nhiều lần không lỗi (áp tay vào database đang có dữ liệu).
CREATE TABLE IF NOT EXISTS crm_events (
    id            UUID PRIMARY KEY,
    anonymous_id  VARCHAR(64)  NOT NULL,
    customer_id   UUID REFERENCES customers(user_id) ON DELETE SET NULL,
    product_id    UUID         NOT NULL REFERENCES products(id) ON DELETE CASCADE,
    event_type    VARCHAR(20)  NOT NULL,
    dwell_seconds INT,
    occurred_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT crm_events_type_chk
        CHECK (event_type IN ('VIEWED', 'ENGAGED', 'ADD_TO_CART', 'ADD_TO_BUILD', 'WATCH')),
    CONSTRAINT crm_events_dwell_chk CHECK (dwell_seconds IS NULL OR dwell_seconds >= 0)
);

-- Tracking tổng thể: sản phẩm nào được quan tâm nhiều nhất trong khoảng thời gian.
CREATE INDEX IF NOT EXISTS crm_events_product_idx
    ON crm_events (product_id, occurred_at DESC);

-- Tracking từng khách: khách X đang quan tâm sản phẩm nào.
CREATE INDEX IF NOT EXISTS crm_events_customer_idx
    ON crm_events (customer_id, occurred_at DESC);

-- Gộp lịch sử ẩn danh vào tài khoản khi đăng nhập; chống trùng VIEWED theo anonymous_id.
CREATE INDEX IF NOT EXISTS crm_events_anon_idx
    ON crm_events (anonymous_id, product_id, occurred_at DESC);
