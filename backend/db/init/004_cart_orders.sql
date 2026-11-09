CREATE TABLE IF NOT EXISTS carts (id UUID PRIMARY KEY, user_id UUID NOT NULL UNIQUE REFERENCES users(id));
CREATE TABLE IF NOT EXISTS cart_items (
    id UUID PRIMARY KEY, cart_id UUID NOT NULL REFERENCES carts(id), product_id UUID NOT NULL REFERENCES products(id),
    quantity INTEGER NOT NULL CHECK (quantity > 0), UNIQUE (cart_id, product_id)
);
CREATE TABLE IF NOT EXISTS customer_orders (
    id UUID PRIMARY KEY, user_id UUID NOT NULL REFERENCES users(id), status VARCHAR(40) NOT NULL,
    previous_status VARCHAR(40), total BIGINT NOT NULL CHECK (total >= 0), payment_method VARCHAR(20) NOT NULL,
    recipient_name VARCHAR(120) NOT NULL, phone VARCHAR(30) NOT NULL, street VARCHAR(255) NOT NULL,
    ward VARCHAR(120) NOT NULL, province VARCHAR(120) NOT NULL, created_at TIMESTAMPTZ NOT NULL
);
CREATE TABLE IF NOT EXISTS order_items (
    id UUID PRIMARY KEY, order_id UUID NOT NULL REFERENCES customer_orders(id), product_id UUID NOT NULL REFERENCES products(id),
    product_name VARCHAR(255) NOT NULL, unit_price BIGINT NOT NULL CHECK (unit_price >= 0),
    quantity INTEGER NOT NULL CHECK (quantity > 0)
);
CREATE INDEX IF NOT EXISTS customer_orders_user_created_idx ON customer_orders(user_id, created_at DESC);
