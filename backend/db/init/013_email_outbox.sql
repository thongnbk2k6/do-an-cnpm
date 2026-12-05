-- CRM giai đoạn 1: hàng đợi email (outbox).
-- Mọi nơi chỉ INSERT vào đây; EmailDispatchJob lấy các dòng đến hạn để render + gửi.
-- Viết để chạy lại nhiều lần không lỗi (áp tay vào database đang có dữ liệu).
CREATE TABLE IF NOT EXISTS email_outbox (
    id           UUID PRIMARY KEY,
    customer_id  UUID REFERENCES customers(user_id) ON DELETE SET NULL,
    to_email     VARCHAR(255) NOT NULL,
    kind         VARCHAR(50)  NOT NULL,
    template     VARCHAR(80)  NOT NULL,
    subject      VARCHAR(255) NOT NULL,
    payload      TEXT         NOT NULL DEFAULT '{}',
    dedupe_key   VARCHAR(200),
    status       VARCHAR(20)  NOT NULL DEFAULT 'PENDING',
    scheduled_at TIMESTAMPTZ  NOT NULL DEFAULT now(),
    attempts     INT          NOT NULL DEFAULT 0,
    last_error   VARCHAR(500),
    sent_at      TIMESTAMPTZ,
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT email_outbox_status_chk
        CHECK (status IN ('PENDING', 'SENDING', 'SENT', 'FAILED', 'SUPPRESSED')),
    CONSTRAINT email_outbox_attempts_chk CHECK (attempts >= 0),
    CONSTRAINT email_outbox_dedupe_key_unique UNIQUE (dedupe_key)
);

CREATE INDEX IF NOT EXISTS email_outbox_due_idx
    ON email_outbox (scheduled_at) WHERE status = 'PENDING';

CREATE INDEX IF NOT EXISTS email_outbox_customer_idx
    ON email_outbox (customer_id, created_at DESC);
