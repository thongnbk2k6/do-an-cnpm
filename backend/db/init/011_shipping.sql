ALTER TABLE customer_orders
  ADD COLUMN delivered_at TIMESTAMPTZ,
  ADD COLUMN completed_at TIMESTAMPTZ;

ALTER TABLE shipments
  ADD COLUMN created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  ADD COLUMN shipped_at TIMESTAMPTZ,
  ADD COLUMN delivered_at TIMESTAMPTZ,
  ADD COLUMN returned_at TIMESTAMPTZ,
  ADD COLUMN failed_attempts INT NOT NULL DEFAULT 0;

-- cho job tự hoàn tất
CREATE INDEX customer_orders_status_delivered_idx ON customer_orders(status, delivered_at);