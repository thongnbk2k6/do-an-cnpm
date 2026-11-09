CREATE TABLE IF NOT EXISTS pc_builds (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id),
    name VARCHAR(120),
    target_budget BIGINT CHECK (target_budget >= 0)
);

CREATE TABLE IF NOT EXISTS build_items (
    id UUID PRIMARY KEY,
    build_id UUID NOT NULL REFERENCES pc_builds(id),
    product_id UUID NOT NULL REFERENCES products(id),
    quantity INTEGER NOT NULL CHECK (quantity > 0),
    CONSTRAINT uk_build_item_build_product UNIQUE (build_id, product_id)
);
