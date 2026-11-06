ALTER TABLE recommendation_request
    ALTER COLUMN prompt DROP NOT NULL,
    ALTER COLUMN status TYPE VARCHAR(32),
    ADD COLUMN result JSONB,
    ADD COLUMN version BIGINT NOT NULL DEFAULT 0,
    ADD COLUMN created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    ADD COLUMN updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    ADD COLUMN guest_token_hash VARCHAR(64);

-- Bản ghi cũ chưa lưu kết quả thẩm định; giữ đầu vào để tiếp tục qua form thủ công.
UPDATE recommendation_request SET status = 'FALLBACK';

ALTER TABLE recommendation_request
    ADD CONSTRAINT ck_recommendation_request_status
        CHECK (status IN ('NEEDS_CONFIRMATION', 'COMPLETED', 'NO_VALID_BUILD', 'FALLBACK')),
    ADD CONSTRAINT ck_recommendation_request_version CHECK (version >= 0),
    ADD CONSTRAINT ck_recommendation_request_result
        CHECK ((status IN ('COMPLETED', 'NO_VALID_BUILD')) = (result IS NOT NULL)),
    ADD CONSTRAINT ck_recommendation_request_guest_hash
        CHECK (guest_token_hash IS NULL OR guest_token_hash ~ '^[0-9a-f]{64}$'),
    ADD CONSTRAINT ck_recommendation_request_owner
        CHECK (customer_id IS NULL OR guest_token_hash IS NULL);

CREATE INDEX ix_recommendation_request_customer ON recommendation_request (customer_id);
