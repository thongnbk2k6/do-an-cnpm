-- ===== Bảng lưu trữ Test Cases cho Rule (Hỗ trợ API-59, API-60, UC-04 bước 6) =====
CREATE TABLE IF NOT EXISTS compatibility_rule_test_case (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    rule_id UUID NOT NULL REFERENCES compatibility_rule(id) ON DELETE CASCADE,
    name VARCHAR(150) NOT NULL,
    description TEXT,
    payload JSONB NOT NULL,
    expected_findings JSONB NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS ix_rule_test_case_rule ON compatibility_rule_test_case (rule_id);
