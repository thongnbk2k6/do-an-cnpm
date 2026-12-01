-- Catalog: Category, Product, SpecDefinition (weak, Defines), Has_value, CompatibilityRule, Checks.

CREATE TABLE IF NOT EXISTS categories (
    id UUID PRIMARY KEY,
    code VARCHAR(40) NOT NULL UNIQUE,
    name VARCHAR(120) NOT NULL,
    is_required BOOLEAN NOT NULL DEFAULT FALSE
);

-- available_quantity là thuộc tính suy diễn (stock_quantity trừ lượng đang giữ), không lưu.
CREATE TABLE IF NOT EXISTS products (
    id UUID PRIMARY KEY,
    category_id UUID NOT NULL REFERENCES categories(id),
    sku VARCHAR(80) NOT NULL UNIQUE,
    name VARCHAR(255) NOT NULL,
    brand VARCHAR(120) NOT NULL,
    description TEXT,
    image_url VARCHAR(2048),
    price BIGINT NOT NULL CHECK (price >= 0),
    stock_quantity INTEGER NOT NULL CHECK (stock_quantity >= 0),
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    -- Cho phép product_spec_values tham chiếu (product, category) để ép spec cùng category với product.
    CONSTRAINT uk_products_id_category UNIQUE (id, category_id)
);
CREATE INDEX IF NOT EXISTS products_category_idx ON products(category_id);

-- Weak entity, khóa riêng phần spec_key, phụ thuộc Category qua quan hệ định danh Defines.
CREATE TABLE IF NOT EXISTS spec_definitions (
    category_id UUID NOT NULL REFERENCES categories(id) ON DELETE CASCADE,
    spec_key VARCHAR(60) NOT NULL,
    value_type VARCHAR(20) NOT NULL CHECK (value_type IN ('STRING', 'NUMBER', 'BOOLEAN', 'LIST')),
    unit VARCHAR(20),
    is_filterable BOOLEAN NOT NULL DEFAULT FALSE,
    PRIMARY KEY (category_id, spec_key)
);

-- Quan hệ Has_value (Product N - N SpecDefinition, thuộc tính value).
-- LIST được lưu dạng các phần tử cách nhau bằng dấu phẩy.
-- Hai khóa ngoại DEFERRABLE để có thể đổi category của product và thay spec trong cùng transaction.
CREATE TABLE IF NOT EXISTS product_spec_values (
    product_id UUID NOT NULL,
    category_id UUID NOT NULL,
    spec_key VARCHAR(60) NOT NULL,
    value VARCHAR(500) NOT NULL,
    PRIMARY KEY (product_id, category_id, spec_key),
    CONSTRAINT fk_psv_product FOREIGN KEY (product_id, category_id)
        REFERENCES products(id, category_id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED,
    CONSTRAINT fk_psv_definition FOREIGN KEY (category_id, spec_key)
        REFERENCES spec_definitions(category_id, spec_key) DEFERRABLE INITIALLY DEFERRED
);

-- parameters mô tả cách kiểm tra, ví dụ
--   {"type":"MATCH","left":{"category":"CPU","spec":"socket"},"right":{"category":"MAINBOARD","spec":"socket"},"label":"..."}
--   {"type":"AT_LEAST","left":{"category":"PSU","spec":"wattage"},"right":{"category":"GPU","spec":"recommendedPsuW"},"label":"..."}
CREATE TABLE IF NOT EXISTS compatibility_rules (
    id UUID PRIMARY KEY,
    name VARCHAR(80) NOT NULL UNIQUE,
    severity VARCHAR(20) NOT NULL CHECK (severity IN ('INFO', 'WARNING', 'ERROR')),
    parameters JSONB NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE
);

-- Quan hệ Checks (SpecDefinition M - N CompatibilityRule).
CREATE TABLE IF NOT EXISTS rule_specs (
    rule_id UUID NOT NULL REFERENCES compatibility_rules(id) ON DELETE CASCADE,
    category_id UUID NOT NULL,
    spec_key VARCHAR(60) NOT NULL,
    PRIMARY KEY (rule_id, category_id, spec_key),
    FOREIGN KEY (category_id, spec_key) REFERENCES spec_definitions(category_id, spec_key) ON DELETE CASCADE
);
