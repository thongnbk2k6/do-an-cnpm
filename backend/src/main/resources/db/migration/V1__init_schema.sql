
-- ===== Users =====

CREATE TABLE users (
    id            UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    email         VARCHAR(255) NOT NULL,
    full_name     VARCHAR(100) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    role          VARCHAR(10)  NOT NULL,
    is_active     BOOLEAN      NOT NULL DEFAULT TRUE,
    CONSTRAINT uq_users_email UNIQUE (email),
    -- Ứng dụng lưu email dạng chữ thường để UNIQUE không bị lách bằng chữ hoa.
    CONSTRAINT ck_users_email_lower CHECK (email = lower(email)),
    CONSTRAINT ck_users_role CHECK (role IN ('CUSTOMER', 'STAFF', 'OWNER'))
);

CREATE TABLE customer (
    user_id UUID        PRIMARY KEY REFERENCES users (id) ON DELETE RESTRICT,
    phone   VARCHAR(20)
);

CREATE TABLE customer_address (
    customer_id UUID         NOT NULL REFERENCES customer (user_id) ON DELETE CASCADE,
    address_no  SMALLINT     NOT NULL,
    street      VARCHAR(255) NOT NULL,
    ward        VARCHAR(100) NOT NULL,
    province    VARCHAR(100) NOT NULL,
    PRIMARY KEY (customer_id, address_no)
);

CREATE TABLE staff (
    user_id UUID PRIMARY KEY REFERENCES users (id) ON DELETE RESTRICT
);

CREATE TABLE staff_permission (
    staff_id   UUID        NOT NULL REFERENCES staff (user_id) ON DELETE CASCADE,
    permission VARCHAR(40) NOT NULL,
    PRIMARY KEY (staff_id, permission)
);

-- Chỉ lưu SHA-256 của refresh token, không lưu token gốc.
CREATE TABLE refresh_token (
    id         UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id    UUID        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    token_hash VARCHAR(64) NOT NULL,
    expires_at TIMESTAMPTZ NOT NULL,
    revoked_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_refresh_token_hash UNIQUE (token_hash)
);
CREATE INDEX ix_refresh_token_user ON refresh_token (user_id);

-- ===== Catalogue and compatibility =====

CREATE TABLE category (
    id          UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    name        VARCHAR(50) NOT NULL,
    is_required BOOLEAN     NOT NULL DEFAULT FALSE
);

CREATE TABLE spec_definition (
    category_id   UUID        NOT NULL REFERENCES category (id) ON DELETE RESTRICT,
    spec_key      VARCHAR(50) NOT NULL,
    value_type    VARCHAR(10) NOT NULL,
    unit          VARCHAR(10),
    is_filterable BOOLEAN     NOT NULL DEFAULT FALSE,
    PRIMARY KEY (category_id, spec_key)
);

CREATE TABLE product (
    id             UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    sku            VARCHAR(50)  NOT NULL,
    name           VARCHAR(200) NOT NULL,
    brand          VARCHAR(50)  NOT NULL,
    price          BIGINT       NOT NULL,
    stock_quantity INT          NOT NULL DEFAULT 0,
    category_id    UUID         NOT NULL REFERENCES category (id) ON DELETE RESTRICT,
    CONSTRAINT uq_product_sku UNIQUE (sku),
    CONSTRAINT ck_product_price CHECK (price >= 0),
    CONSTRAINT ck_product_stock CHECK (stock_quantity >= 0)
);
CREATE INDEX ix_product_category ON product (category_id);

-- Việc spec_key phải thuộc đúng category của product do catalogue service kiểm tra (3.1.5).
CREATE TABLE product_spec (
    product_id  UUID         NOT NULL REFERENCES product (id) ON DELETE CASCADE,
    category_id UUID         NOT NULL,
    spec_key    VARCHAR(50)  NOT NULL,
    value       VARCHAR(100) NOT NULL,
    PRIMARY KEY (product_id, category_id, spec_key),
    FOREIGN KEY (category_id, spec_key) REFERENCES spec_definition (category_id, spec_key) ON DELETE RESTRICT
);
CREATE INDEX ix_product_spec_filter ON product_spec (category_id, spec_key, value);

CREATE TABLE compatibility_rule (
    id         UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    name       VARCHAR(100) NOT NULL,
    severity   VARCHAR(10)  NOT NULL,
    parameters JSONB        NOT NULL DEFAULT '{}',
    is_active  BOOLEAN      NOT NULL DEFAULT TRUE,
    CONSTRAINT ck_compatibility_rule_severity CHECK (severity IN ('BLOCKING', 'WARNING', 'SUGGESTION'))
);

CREATE TABLE rule_spec (
    rule_id     UUID        NOT NULL REFERENCES compatibility_rule (id) ON DELETE CASCADE,
    category_id UUID        NOT NULL,
    spec_key    VARCHAR(50) NOT NULL,
    PRIMARY KEY (rule_id, category_id, spec_key),
    FOREIGN KEY (category_id, spec_key) REFERENCES spec_definition (category_id, spec_key) ON DELETE RESTRICT
);

-- ===== PC build and AI =====

CREATE TABLE recommendation_request (
    id          UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    prompt      TEXT        NOT NULL,
    constraints JSONB,
    status      VARCHAR(15) NOT NULL,
    customer_id UUID        REFERENCES customer (user_id) ON DELETE SET NULL
);

CREATE TABLE pc_build (
    id                UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    name              VARCHAR(100) NOT NULL,
    target_budget     BIGINT,
    customer_id       UUID         NOT NULL REFERENCES customer (user_id) ON DELETE CASCADE,
    recommendation_id UUID         REFERENCES recommendation_request (id) ON DELETE SET NULL,
    explanation       TEXT,
    CONSTRAINT ck_pc_build_budget CHECK (target_budget IS NULL OR target_budget >= 0)
);
CREATE INDEX ix_pc_build_customer ON pc_build (customer_id);

CREATE TABLE build_item (
    build_id   UUID NOT NULL REFERENCES pc_build (id) ON DELETE CASCADE,
    product_id UUID NOT NULL REFERENCES product (id) ON DELETE RESTRICT,
    quantity   INT  NOT NULL,
    PRIMARY KEY (build_id, product_id),
    CONSTRAINT ck_build_item_quantity CHECK (quantity > 0)
);

-- ===== Cart and orders =====

CREATE TABLE cart (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    customer_id UUID NOT NULL REFERENCES customer (user_id) ON DELETE CASCADE,
    CONSTRAINT uq_cart_customer UNIQUE (customer_id)
);

CREATE TABLE cart_item (
    cart_id    UUID NOT NULL REFERENCES cart (id) ON DELETE CASCADE,
    product_id UUID NOT NULL REFERENCES product (id) ON DELETE RESTRICT,
    quantity   INT  NOT NULL,
    PRIMARY KEY (cart_id, product_id),
    CONSTRAINT ck_cart_item_quantity CHECK (quantity > 0)
);

CREATE TABLE promotion (
    id             UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    code           VARCHAR(30) NOT NULL,
    discount_value BIGINT      NOT NULL,
    usage_limit    INT,
    valid_until    TIMESTAMPTZ NOT NULL,
    CONSTRAINT uq_promotion_code UNIQUE (code),
    CONSTRAINT ck_promotion_discount CHECK (discount_value >= 0),
    CONSTRAINT ck_promotion_usage_limit CHECK (usage_limit IS NULL OR usage_limit >= 0)
);

CREATE TABLE orders (
    id               UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    status           VARCHAR(20) NOT NULL,
    total            BIGINT      NOT NULL,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    shipping_address TEXT        NOT NULL,
    reserved_until   TIMESTAMPTZ,
    customer_id      UUID        NOT NULL REFERENCES customer (user_id) ON DELETE RESTRICT,
    staff_id         UUID        REFERENCES staff (user_id) ON DELETE RESTRICT,
    promotion_id     UUID        REFERENCES promotion (id) ON DELETE RESTRICT,
    CONSTRAINT ck_orders_total CHECK (total >= 0),
    -- Trạng thái theo 2.4.3 (gồm phần mở rộng hủy/hoàn tiền của AD-04).
    CONSTRAINT ck_orders_status CHECK (status IN (
        'PENDING_PAYMENT', 'CONFIRMED', 'PROCESSING', 'ON_HOLD', 'SHIPPED', 'DELIVERED',
        'CANCEL_REQUESTED', 'CANCELLED', 'REFUND_PENDING', 'REFUNDED'))
);
CREATE INDEX ix_orders_customer_created ON orders (customer_id, created_at);
CREATE INDEX ix_orders_status_reserved ON orders (status, reserved_until);

CREATE TABLE order_item (
    order_id   UUID     NOT NULL REFERENCES orders (id) ON DELETE CASCADE,
    line_no    SMALLINT NOT NULL,
    product_id UUID     NOT NULL REFERENCES product (id) ON DELETE RESTRICT,
    quantity   INT      NOT NULL,
    unit_price BIGINT   NOT NULL,
    PRIMARY KEY (order_id, line_no),
    CONSTRAINT ck_order_item_quantity CHECK (quantity > 0),
    CONSTRAINT ck_order_item_price CHECK (unit_price >= 0)
);

CREATE TABLE payment (
    id       UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    order_id UUID        NOT NULL REFERENCES orders (id) ON DELETE RESTRICT,
    type     VARCHAR(10) NOT NULL,
    method   VARCHAR(10) NOT NULL,
    amount   BIGINT      NOT NULL,
    status   VARCHAR(15) NOT NULL,
    CONSTRAINT ck_payment_amount CHECK (amount >= 0)
);
CREATE INDEX ix_payment_order ON payment (order_id);

CREATE TABLE shipment (
    id              UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    order_id        UUID        NOT NULL REFERENCES orders (id) ON DELETE RESTRICT,
    tracking_number VARCHAR(50),
    carrier         VARCHAR(50),
    status          VARCHAR(15) NOT NULL,
    CONSTRAINT uq_shipment_order UNIQUE (order_id),
    CONSTRAINT uq_shipment_tracking UNIQUE (tracking_number)
);
