CREATE TABLE IF NOT EXISTS categories (
    id UUID PRIMARY KEY,
    code VARCHAR(40) NOT NULL UNIQUE,
    name VARCHAR(120) NOT NULL
);

CREATE TABLE IF NOT EXISTS products (
    id UUID PRIMARY KEY,
    sku VARCHAR(80) NOT NULL UNIQUE,
    name VARCHAR(255) NOT NULL,
    brand VARCHAR(120) NOT NULL,
    description TEXT,
    price BIGINT NOT NULL CHECK (price >= 0),
    quantity INTEGER NOT NULL CHECK (quantity >= 0),
    image_url VARCHAR(2048),
    active BOOLEAN NOT NULL,
    category_id UUID NOT NULL REFERENCES categories(id),
    specifications JSONB NOT NULL DEFAULT '{}'::jsonb
);
