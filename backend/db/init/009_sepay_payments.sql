BEGIN;

ALTER TABLE customer_orders
    ADD COLUMN IF NOT EXISTS reserved_until TIMESTAMPTZ;

CREATE INDEX IF NOT EXISTS customer_orders_reservation_idx
    ON customer_orders (status, reserved_until);

CREATE INDEX IF NOT EXISTS order_items_product_order_idx
    ON order_items (product_id, order_id);

CREATE TABLE IF NOT EXISTS payments (
    id UUID PRIMARY KEY,
    order_id UUID NOT NULL REFERENCES customer_orders(id),
    type VARCHAR(10) NOT NULL CHECK (type IN ('PAYMENT', 'REFUND')),
    method VARCHAR(10) NOT NULL CHECK (method IN ('COD', 'SEPAY')),
    amount BIGINT NOT NULL CHECK (amount >= 0),
    status VARCHAR(20) NOT NULL
        CHECK (status IN ('PENDING', 'SUCCESS', 'FAILED', 'CANCELLED', 'EXPIRED')),
    original_payment_id UUID REFERENCES payments(id),
    provider_reference VARCHAR(64) UNIQUE,
    provider_order_id VARCHAR(128),
    provider_transaction_id VARCHAR(128) UNIQUE,
    applied_to_order BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    completed_at TIMESTAMPTZ,
    CHECK (
        (type = 'PAYMENT' AND original_payment_id IS NULL)
        OR (type = 'REFUND' AND original_payment_id IS NOT NULL)
    ),
    CHECK (
        NOT applied_to_order OR (type = 'PAYMENT' AND status = 'SUCCESS')
    )
);

CREATE INDEX IF NOT EXISTS payments_order_idx ON payments (order_id);

CREATE UNIQUE INDEX IF NOT EXISTS payments_one_pending_charge_idx
    ON payments (order_id)
    WHERE type = 'PAYMENT' AND status = 'PENDING';

CREATE UNIQUE INDEX IF NOT EXISTS payments_one_applied_charge_idx
    ON payments (order_id)
    WHERE applied_to_order;

COMMIT;