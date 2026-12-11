-- Nhân viên xử lý các thanh toán SePay cần xem lại (trả trễ, sai số tiền, giao dịch trùng, void).
-- REFUNDED: đã chuyển khoản trả khách, resolution_ref là mã giao dịch ngân hàng.
-- NO_ACTION: không cần hoàn tiền, resolution_ref là ghi chú lý do.
BEGIN;

ALTER TABLE payment_reviews
    ADD COLUMN IF NOT EXISTS resolution VARCHAR(20),
    ADD COLUMN IF NOT EXISTS resolution_ref VARCHAR(255),
    ADD COLUMN IF NOT EXISTS resolved_by UUID REFERENCES users(id),
    ADD COLUMN IF NOT EXISTS resolved_at TIMESTAMPTZ;

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'payment_reviews_resolution_check') THEN
        ALTER TABLE payment_reviews ADD CONSTRAINT payment_reviews_resolution_check CHECK (
            (resolution IS NULL AND resolution_ref IS NULL AND resolved_by IS NULL AND resolved_at IS NULL)
            OR (resolution IN ('REFUNDED', 'NO_ACTION') AND resolution_ref IS NOT NULL
                AND resolved_by IS NOT NULL AND resolved_at IS NOT NULL)
        );
    END IF;
END $$;

CREATE INDEX IF NOT EXISTS payment_reviews_open_idx
    ON payment_reviews (created_at)
    WHERE resolved_at IS NULL;

COMMIT;
