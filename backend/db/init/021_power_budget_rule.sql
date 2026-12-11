-- FR-16: ước tính công suất cần thiết = (TDP CPU + TDP GPU + 100W cho các linh kiện còn lại) × 1.2 (hệ số an toàn),
-- so với công suất nguồn. baseW và margin nằm trong parameters nên đổi được mà không cần sửa code.
-- Rule PSU_WATTAGE (nguồn ≥ mức khuyến nghị của GPU) vẫn giữ nguyên.
BEGIN;

INSERT INTO compatibility_rules (id, name, severity, parameters, is_active) VALUES
  ('20000000-0000-0000-0000-000000000004', 'PSU_POWER_BUDGET', 'WARNING',
   '{"type": "POWER_BUDGET", "label": "Công suất nguồn so với mức tiêu thụ ước tính",
     "consumers": [{"category": "CPU", "spec": "tdpW"}, {"category": "GPU", "spec": "tdpW"}],
     "supply": {"category": "PSU", "spec": "wattage"}, "baseW": 100, "margin": 1.2}', TRUE)
ON CONFLICT (name) DO NOTHING;

INSERT INTO rule_specs (rule_id, category_id, spec_key)
SELECT r.id, c.id, v.spec_key
FROM (VALUES
  ('PSU_POWER_BUDGET', 'CPU', 'tdpW'),
  ('PSU_POWER_BUDGET', 'GPU', 'tdpW'),
  ('PSU_POWER_BUDGET', 'PSU', 'wattage')
) AS v(rule_name, category_code, spec_key)
JOIN compatibility_rules r ON r.name = v.rule_name
JOIN categories c ON c.code = v.category_code
ON CONFLICT DO NOTHING;

COMMIT;
