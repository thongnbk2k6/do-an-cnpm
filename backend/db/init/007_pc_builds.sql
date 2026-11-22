-- RecommendationRequest (Submits), PCBuild (Saves, Produces), Includes.

-- customer_id NULL cho khách vãng lai dùng AI Builder.
CREATE TABLE IF NOT EXISTS recommendation_requests (
    id UUID PRIMARY KEY,
    customer_id UUID REFERENCES customers(user_id) ON DELETE SET NULL,
    prompt TEXT,
    constraints JSONB,
    status VARCHAR(30) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL
);
CREATE INDEX IF NOT EXISTS recommendation_requests_customer_idx ON recommendation_requests(customer_id);

-- Produces là 1 - N: khóa ngoại và thuộc tính explanation của quan hệ nằm ở phía N (pc_builds).
CREATE TABLE IF NOT EXISTS pc_builds (
    id UUID PRIMARY KEY,
    customer_id UUID NOT NULL REFERENCES customers(user_id) ON DELETE CASCADE,
    recommendation_request_id UUID REFERENCES recommendation_requests(id) ON DELETE SET NULL,
    explanation TEXT,
    name VARCHAR(120),
    target_budget BIGINT CHECK (target_budget >= 0)
);
CREATE INDEX IF NOT EXISTS pc_builds_customer_idx ON pc_builds(customer_id);

-- Quan hệ Includes (PCBuild M - N Product, thuộc tính quantity).
CREATE TABLE IF NOT EXISTS build_items (
    build_id UUID NOT NULL REFERENCES pc_builds(id) ON DELETE CASCADE,
    product_id UUID NOT NULL REFERENCES products(id),
    quantity INTEGER NOT NULL CHECK (quantity > 0),
    PRIMARY KEY (build_id, product_id)
);
