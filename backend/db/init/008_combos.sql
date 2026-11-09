CREATE TABLE IF NOT EXISTS combos (
    id UUID PRIMARY KEY,
    name VARCHAR(150) NOT NULL,
    description TEXT,
    use_case VARCHAR(40) NOT NULL,
    is_active BOOLEAN NOT NULL
);

CREATE TABLE IF NOT EXISTS combo_items (
    id UUID PRIMARY KEY,
    combo_id UUID NOT NULL REFERENCES combos(id),
    product_id UUID NOT NULL REFERENCES products(id),
    quantity INTEGER NOT NULL CHECK (quantity > 0),
    CONSTRAINT uk_combo_item_combo_product UNIQUE (combo_id, product_id)
);
