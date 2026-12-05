-- CRM giai đoạn 4: theo dõi sản phẩm + thông báo sản phẩm (staff bấm gửi).
-- Viết để chạy lại nhiều lần không lỗi (áp tay vào database đang có dữ liệu).

-- Danh sách theo dõi "cứng": chỉ đổi khi khách tự bỏ theo dõi (ghi unwatched_at, không xoá dòng).
CREATE TABLE IF NOT EXISTS product_watches (
    customer_id   UUID        NOT NULL REFERENCES customers(user_id) ON DELETE CASCADE,
    product_id    UUID        NOT NULL REFERENCES products(id) ON DELETE CASCADE,
    watched_at    TIMESTAMPTZ NOT NULL,
    watched_price BIGINT      NOT NULL,   -- giá lúc bắt đầu theo dõi: so ngưỡng giảm giá + hiện trong email
    unwatched_at  TIMESTAMPTZ,            -- null = đang theo dõi
    PRIMARY KEY (customer_id, product_id),
    CONSTRAINT product_watches_price_chk CHECK (watched_price >= 0)
);

-- Người đang theo dõi một sản phẩm, theo thứ tự theo dõi sớm nhất.
CREATE INDEX IF NOT EXISTS product_watches_active_idx
    ON product_watches (product_id, watched_at) WHERE unwatched_at IS NULL;

-- Đề xuất thông báo do hệ thống tạo khi sản phẩm thay đổi; staff bấm gửi (hoặc bỏ qua).
CREATE TABLE IF NOT EXISTS product_notices (
    id              UUID PRIMARY KEY,
    product_id      UUID         NOT NULL REFERENCES products(id) ON DELETE CASCADE,
    type            VARCHAR(20)  NOT NULL,
    status          VARCHAR(20)  NOT NULL DEFAULT 'PENDING_APPROVAL',
    old_price       BIGINT,
    new_price       BIGINT,
    old_stock       INT,
    new_stock       INT,
    summary         VARCHAR(500) NOT NULL,   -- hệ thống mô tả thay đổi
    message         VARCHAR(1000),           -- lời nhắn staff thêm vào email
    recipient_count INT,                     -- số người đã gửi (khi SENT)
    decided_by      UUID REFERENCES staff(user_id) ON DELETE SET NULL,
    decided_at      TIMESTAMPTZ,
    decision_note   VARCHAR(255),            -- vd lý do hệ thống tự bỏ qua
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT product_notices_type_chk CHECK (type IN ('PRICE_DROP', 'RESTOCK', 'INFO_UPDATE')),
    CONSTRAINT product_notices_status_chk CHECK (status IN ('PENDING_APPROVAL', 'SENT', 'DISMISSED'))
);

CREATE INDEX IF NOT EXISTS product_notices_status_idx ON product_notices (status, created_at DESC);
-- Mỗi sản phẩm + loại chỉ có tối đa 1 đề xuất đang chờ (gộp thay đổi).
CREATE UNIQUE INDEX IF NOT EXISTS product_notices_one_pending_idx
    ON product_notices (product_id, type) WHERE status = 'PENDING_APPROVAL';

-- Ai đã nhận thông báo nào (không gửi trùng; tra được "khách A đã được báo chưa").
CREATE TABLE IF NOT EXISTS product_notice_deliveries (
    notice_id   UUID        NOT NULL REFERENCES product_notices(id) ON DELETE CASCADE,
    customer_id UUID        NOT NULL REFERENCES customers(user_id) ON DELETE CASCADE,
    email_id    UUID REFERENCES email_outbox(id) ON DELETE SET NULL,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (notice_id, customer_id)
);
