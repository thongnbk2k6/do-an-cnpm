-- Cart (Has, Contains), Order (Places, Processes, Applies, Has_line, Paid_by, Shipped_via) và lịch sử trạng thái.

CREATE TABLE IF NOT EXISTS carts (
    id UUID PRIMARY KEY,
    customer_id UUID NOT NULL UNIQUE REFERENCES customers(user_id) ON DELETE CASCADE
);

-- Quan hệ Contains (Cart M - N Product, thuộc tính quantity).
CREATE TABLE IF NOT EXISTS cart_items (
    cart_id UUID NOT NULL REFERENCES carts(id) ON DELETE CASCADE,
    product_id UUID NOT NULL REFERENCES products(id),
    quantity INTEGER NOT NULL CHECK (quantity > 0),
    PRIMARY KEY (cart_id, product_id)
);

CREATE TABLE IF NOT EXISTS promotions (
    id UUID PRIMARY KEY,
    code VARCHAR(40) NOT NULL UNIQUE,
    discount_value BIGINT NOT NULL CHECK (discount_value >= 0),
    usage_limit INTEGER CHECK (usage_limit >= 0),
    valid_until TIMESTAMPTZ
);

-- shipping_address là thuộc tính phức hợp: recipient_name, phone, street, ward, province.
CREATE TABLE IF NOT EXISTS customer_orders (
    id UUID PRIMARY KEY,
    customer_id UUID NOT NULL REFERENCES customers(user_id),
    staff_id UUID REFERENCES staff(user_id),
    promotion_id UUID REFERENCES promotions(id),
    status VARCHAR(40) NOT NULL,
    total BIGINT NOT NULL CHECK (total >= 0),
    created_at TIMESTAMPTZ NOT NULL,
    reserved_until TIMESTAMPTZ,
    recipient_name VARCHAR(120) NOT NULL,
    phone VARCHAR(30) NOT NULL,
    street VARCHAR(255) NOT NULL,
    ward VARCHAR(120) NOT NULL,
    province VARCHAR(120) NOT NULL
);
CREATE INDEX IF NOT EXISTS customer_orders_customer_created_idx ON customer_orders(customer_id, created_at DESC);

-- Weak entity OrderItem, khóa riêng phần line_no. product_name, sku, unit_price là ảnh chụp lúc đặt.
CREATE TABLE IF NOT EXISTS order_items (
    order_id UUID NOT NULL REFERENCES customer_orders(id) ON DELETE CASCADE,
    line_no INTEGER NOT NULL CHECK (line_no > 0),
    product_id UUID NOT NULL REFERENCES products(id),
    product_name VARCHAR(255) NOT NULL,
    sku VARCHAR(80) NOT NULL,
    unit_price BIGINT NOT NULL CHECK (unit_price >= 0),
    quantity INTEGER NOT NULL CHECK (quantity > 0),
    PRIMARY KEY (order_id, line_no)
);

-- type: PAYMENT hoặc REFUND; REFUND tham chiếu giao dịch gốc qua original_payment_id.
CREATE TABLE IF NOT EXISTS payments (
    id UUID PRIMARY KEY,
    order_id UUID NOT NULL REFERENCES customer_orders(id) ON DELETE CASCADE,
    type VARCHAR(20) NOT NULL CHECK (type IN ('PAYMENT', 'REFUND')),
    method VARCHAR(20) NOT NULL,
    amount BIGINT NOT NULL CHECK (amount >= 0),
    status VARCHAR(20) NOT NULL,
    original_payment_id UUID REFERENCES payments(id),
    provider_reference VARCHAR(255)
);
CREATE INDEX IF NOT EXISTS payments_order_idx ON payments(order_id);

CREATE TABLE IF NOT EXISTS shipments (
    id UUID PRIMARY KEY,
    order_id UUID NOT NULL UNIQUE REFERENCES customer_orders(id) ON DELETE CASCADE,
    carrier VARCHAR(80),
    tracking_number VARCHAR(120),
    status VARCHAR(40) NOT NULL
);

CREATE TABLE IF NOT EXISTS order_status_history (
    id UUID PRIMARY KEY,
    order_id UUID NOT NULL REFERENCES customer_orders(id) ON DELETE CASCADE,
    changed_by UUID REFERENCES users(id),
    previous_status VARCHAR(40),
    new_status VARCHAR(40) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL
);
CREATE INDEX IF NOT EXISTS order_status_history_order_idx ON order_status_history(order_id, created_at);
