BEGIN;

ALTER TABLE customer_orders
    ADD COLUMN checkout_key UUID,
    ADD COLUMN payment_method VARCHAR(10) NOT NULL DEFAULT 'COD'
        CHECK (payment_method IN ('COD', 'SEPAY'));

CREATE INDEX IF NOT EXISTS customer_orders_reservation_idx
    ON customer_orders (status, reserved_until);

CREATE UNIQUE INDEX IF NOT EXISTS customer_orders_customer_checkout_key_uidx
    ON customer_orders (customer_id, checkout_key)
    WHERE checkout_key IS NOT NULL;

CREATE INDEX IF NOT EXISTS order_items_product_order_idx
    ON order_items (product_id, order_id);

ALTER TABLE payments
    ADD COLUMN provider_order_id VARCHAR(128),
    ADD COLUMN provider_transaction_id VARCHAR(128) UNIQUE,
    ADD COLUMN provider_terminal_at TIMESTAMPTZ,
    ADD COLUMN refund_evidence_ref VARCHAR(128),
    ADD COLUMN refund_confirmed_by UUID REFERENCES users(id),
    ADD COLUMN applied_to_order BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    ADD COLUMN completed_at TIMESTAMPTZ,
    ADD CONSTRAINT payments_provider_reference_key UNIQUE (provider_reference),
    ADD CONSTRAINT payments_method_check CHECK (method IN ('COD', 'SEPAY')),
    ADD CONSTRAINT payments_status_check
        CHECK (status IN ('PENDING', 'SUCCESS', 'FAILED', 'CANCELLED', 'EXPIRED')),
    ADD CONSTRAINT payments_original_payment_check CHECK (
        (type = 'PAYMENT' AND original_payment_id IS NULL)
        OR (type = 'REFUND' AND original_payment_id IS NOT NULL)
    ),
    ADD CONSTRAINT payments_applied_to_order_check CHECK (
        NOT applied_to_order OR (type = 'PAYMENT' AND status = 'SUCCESS')
    );

CREATE INDEX IF NOT EXISTS payments_order_idx ON payments (order_id);

CREATE UNIQUE INDEX IF NOT EXISTS payments_one_pending_charge_idx
    ON payments (order_id)
    WHERE type = 'PAYMENT' AND status = 'PENDING';

CREATE UNIQUE INDEX IF NOT EXISTS payments_one_applied_charge_idx
    ON payments (order_id)
    WHERE applied_to_order;

CREATE UNIQUE INDEX IF NOT EXISTS payments_one_refund_per_charge_uidx
    ON payments (original_payment_id)
    WHERE type = 'REFUND';

CREATE UNIQUE INDEX IF NOT EXISTS payments_refund_evidence_uidx
    ON payments (refund_evidence_ref)
    WHERE refund_evidence_ref IS NOT NULL;

CREATE TABLE IF NOT EXISTS payment_reviews (
    id UUID PRIMARY KEY,
    payment_id UUID NOT NULL REFERENCES payments(id),
    reason VARCHAR(40) NOT NULL,
    observation_ref VARCHAR(128) NOT NULL,
    observed_amount_vnd BIGINT,
    created_at TIMESTAMPTZ NOT NULL,
    UNIQUE (payment_id, reason, observation_ref)
);

COMMIT;
