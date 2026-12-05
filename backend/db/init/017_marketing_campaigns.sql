-- CRM giai đoạn 5: email gợi ý theo sở thích. Hệ thống gom khách đủ điều kiện thành "chiến dịch",
-- staff có quyền CRM_MARKETING xem trước rồi bấm gửi một lần cho cả danh sách.
-- Viết để chạy lại nhiều lần không lỗi (áp tay vào database đang có dữ liệu).

-- Thời điểm sản phẩm được cho vào giỏ: dùng cho trigger "bỏ quên giỏ hàng".
-- Dòng cũ nhận now() lúc chạy migration. Tăng số lượng không đổi added_at.
ALTER TABLE cart_items ADD COLUMN IF NOT EXISTS added_at TIMESTAMPTZ NOT NULL DEFAULT now();

CREATE TABLE IF NOT EXISTS marketing_campaigns (
    id               UUID PRIMARY KEY,
    trigger_type     VARCHAR(30)  NOT NULL,
    status           VARCHAR(20)  NOT NULL DEFAULT 'PENDING_APPROVAL',
    product_id       UUID REFERENCES products(id) ON DELETE CASCADE,  -- chỉ trigger giảm giá
    old_price        BIGINT,
    new_price        BIGINT,
    summary          VARCHAR(500) NOT NULL,   -- hệ thống mô tả lý do tạo chiến dịch
    eligible_count   INT          NOT NULL DEFAULT 0,
    suppressed_count INT          NOT NULL DEFAULT 0,
    sent_count       INT,                     -- số email thật sự xếp hàng khi bấm gửi
    message          VARCHAR(1000),           -- lời nhắn staff thêm vào email
    decided_by       UUID REFERENCES staff(user_id) ON DELETE SET NULL,
    decided_at       TIMESTAMPTZ,
    decision_note    VARCHAR(255),
    created_at       TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at       TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT marketing_campaigns_trigger_chk
        CHECK (trigger_type IN ('PRICE_DROP_INTEREST', 'ABANDONED_CART', 'ENGAGED_DIGEST')),
    CONSTRAINT marketing_campaigns_status_chk CHECK (status IN ('PENDING_APPROVAL', 'SENT', 'DISMISSED')),
    CONSTRAINT marketing_campaigns_product_chk
        CHECK ((trigger_type = 'PRICE_DROP_INTEREST') = (product_id IS NOT NULL))
);

CREATE INDEX IF NOT EXISTS marketing_campaigns_status_idx ON marketing_campaigns (status, created_at DESC);
-- Mỗi trigger (và mỗi sản phẩm với trigger giảm giá) chỉ có tối đa 1 chiến dịch đang chờ: lần quét sau cập nhật vào đó.
CREATE UNIQUE INDEX IF NOT EXISTS marketing_campaigns_one_pending_idx
    ON marketing_campaigns (trigger_type, COALESCE(product_id, '00000000-0000-0000-0000-000000000000'::uuid))
    WHERE status = 'PENDING_APPROVAL';

-- Từng khách trong chiến dịch: gợi ý sản phẩm nào, được gửi hay bị chặn và vì sao.
CREATE TABLE IF NOT EXISTS marketing_campaign_recipients (
    campaign_id     UUID         NOT NULL REFERENCES marketing_campaigns(id) ON DELETE CASCADE,
    customer_id     UUID         NOT NULL REFERENCES customers(user_id) ON DELETE CASCADE,
    status          VARCHAR(20)  NOT NULL,
    suppress_reason VARCHAR(30),
    product_ids     VARCHAR(1000) NOT NULL DEFAULT '',  -- id sản phẩm gợi ý, cách nhau bởi dấu phẩy
    dedupe_key      VARCHAR(200),
    email_id        UUID REFERENCES email_outbox(id) ON DELETE SET NULL,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    PRIMARY KEY (campaign_id, customer_id),
    CONSTRAINT mcr_status_chk CHECK (status IN ('ELIGIBLE', 'SUPPRESSED', 'SENT')),
    CONSTRAINT mcr_reason_chk CHECK (suppress_reason IS NULL OR suppress_reason IN
        ('NOT_OPTED_IN', 'FREQUENCY_CAP', 'NO_PRODUCTS', 'ALREADY_SENT'))
);

CREATE INDEX IF NOT EXISTS mcr_customer_idx ON marketing_campaign_recipients (customer_id);
-- Giới hạn tần suất: đếm email gợi ý gần đây của một khách.
CREATE INDEX IF NOT EXISTS email_outbox_customer_kind_idx ON email_outbox (customer_id, kind, created_at DESC);
