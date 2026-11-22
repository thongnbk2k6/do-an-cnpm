-- Seed data for local development and demo.
-- Idempotent: every INSERT uses ON CONFLICT DO NOTHING, so re-running is safe.
-- Runs automatically only when the Postgres volume is created for the first time.
-- On an existing volume, apply it manually:
--   docker exec -i backend-postgres-1 psql -U smartpc -d smart_pc_builder < db/init/006_seed.sql

-- ---------------------------------------------------------------------------
-- Demo accounts (passwords are BCrypt hashes, cost 10)
--   customer@smartpc.vn / Customer@123  -> CUSTOMER
--   admin@smartpc.vn    / Admin@123     -> OWNER
-- ---------------------------------------------------------------------------
INSERT INTO users (id, email, full_name, password_hash, role) VALUES
  ('af035721-b281-4066-bddd-a744c404a6c4', 'customer@smartpc.vn', 'Demo Customer',
   '$2a$10$ZtfVaRW7jGWrDtmSkzBNhOeRl0iL/HvbCLWJm61f/O5oOnUVY/rAC', 'CUSTOMER'),
  ('0d8e7230-ff36-4e2a-b5ae-59675a99842d', 'admin@smartpc.vn', 'Demo Admin',
   '$2a$10$O1Dl.dYjzYI6TaBeejW0teSk9kAqN8c488zxrkfCQ1yvAvgRkjZO.', 'OWNER')
ON CONFLICT (email) DO NOTHING;

-- Subtype của từng user (chuyên biệt hóa toàn phần, loại trừ).
-- Tài khoản OWNER/STAFF chỉ có dòng staff, không có customer nên không mua hàng được.
INSERT INTO customers (user_id, role, phone) VALUES
  ('af035721-b281-4066-bddd-a744c404a6c4', 'CUSTOMER', '0901234567')
ON CONFLICT (user_id) DO NOTHING;

INSERT INTO customer_addresses (id, customer_id, street, ward, province) VALUES
  ('40000000-0000-0000-0000-000000000001', 'af035721-b281-4066-bddd-a744c404a6c4',
   '268 Lý Thường Kiệt', 'Phường Diên Hồng', 'TP. Hồ Chí Minh')
ON CONFLICT (id) DO NOTHING;

INSERT INTO staff (user_id, role) VALUES
  ('0d8e7230-ff36-4e2a-b5ae-59675a99842d', 'OWNER')
ON CONFLICT (user_id) DO NOTHING;

INSERT INTO staff_permissions (staff_id, permission) VALUES
  ('0d8e7230-ff36-4e2a-b5ae-59675a99842d', 'PRODUCT_MANAGE'),
  ('0d8e7230-ff36-4e2a-b5ae-59675a99842d', 'INVENTORY_MANAGE'),
  ('0d8e7230-ff36-4e2a-b5ae-59675a99842d', 'ORDER_MANAGE'),
  ('0d8e7230-ff36-4e2a-b5ae-59675a99842d', 'REPORT_VIEW'),
  ('0d8e7230-ff36-4e2a-b5ae-59675a99842d', 'STAFF_MANAGE')
ON CONFLICT DO NOTHING;

-- ---------------------------------------------------------------------------
-- Categories
-- ---------------------------------------------------------------------------
INSERT INTO categories (id, code, name, is_required) VALUES
  ('00000000-0000-0000-0000-0000000000c1', 'CPU',       'Bộ vi xử lý', TRUE),
  ('00000000-0000-0000-0000-0000000000c2', 'MAINBOARD', 'Bo mạch chủ', TRUE),
  ('00000000-0000-0000-0000-0000000000c3', 'RAM',       'RAM', TRUE),
  ('00000000-0000-0000-0000-0000000000c4', 'GPU',       'Card đồ họa', FALSE),
  ('00000000-0000-0000-0000-0000000000c5', 'STORAGE',   'Ổ cứng', TRUE),
  ('00000000-0000-0000-0000-0000000000c6', 'PSU',       'Nguồn', TRUE),
  ('00000000-0000-0000-0000-0000000000c7', 'CASE',      'Vỏ case', TRUE),
  ('00000000-0000-0000-0000-0000000000c8', 'COOLER',    'Tản nhiệt', FALSE)
ON CONFLICT (code) DO NOTHING;

-- ---------------------------------------------------------------------------
-- Products
-- ---------------------------------------------------------------------------
INSERT INTO products (id, category_id, sku, name, brand, description, price, stock_quantity, image_url, is_active) VALUES
  -- CPU
  ('10000000-0000-0000-0000-000000000001', '00000000-0000-0000-0000-0000000000c1', 'CPU-INT-14400F', 'Intel Core i5-14400F', 'Intel',
   'CPU 10 nhân 16 luồng, phù hợp gaming tầm trung.', 4290000, 25, '/images/products/cpu-int-14400f.webp', TRUE),
  ('10000000-0000-0000-0000-000000000002', '00000000-0000-0000-0000-0000000000c1', 'CPU-INT-14700K', 'Intel Core i7-14700K', 'Intel',
   'CPU 20 nhân 28 luồng cho gaming và làm việc nặng.', 9890000, 12, '/images/products/cpu-int-14700k.webp', TRUE),
  ('10000000-0000-0000-0000-000000000003', '00000000-0000-0000-0000-0000000000c1', 'CPU-AMD-7600', 'AMD Ryzen 5 7600', 'AMD',
   'CPU 6 nhân 12 luồng nền tảng AM5, hỗ trợ DDR5.', 4990000, 18, '/images/products/cpu-amd-7600.webp', TRUE),
  ('10000000-0000-0000-0000-000000000004', '00000000-0000-0000-0000-0000000000c1', 'CPU-AMD-7800X3D', 'AMD Ryzen 7 7800X3D', 'AMD',
   'CPU gaming 8 nhân với 3D V-Cache.', 10490000, 0, '/images/products/cpu-amd-7800x3d.webp', TRUE),
  -- MAINBOARD
  ('10000000-0000-0000-0000-000000000011', '00000000-0000-0000-0000-0000000000c2', 'MB-ASUS-B760M-D5', 'ASUS PRIME B760M-A WIFI D5', 'ASUS',
   'Mainboard B760 mATX, DDR5, Wi-Fi 6.', 3590000, 15, '/images/products/mb-asus-b760m-d5.webp', TRUE),
  ('10000000-0000-0000-0000-000000000012', '00000000-0000-0000-0000-0000000000c2', 'MB-MSI-Z790-D5', 'MSI MAG Z790 TOMAHAWK WIFI', 'MSI',
   'Mainboard Z790 ATX hỗ trợ ép xung CPU dòng K.', 6490000, 8, '/images/products/mb-msi-z790-d5.webp', TRUE),
  ('10000000-0000-0000-0000-000000000013', '00000000-0000-0000-0000-0000000000c2', 'MB-GIGA-B650M', 'Gigabyte B650M AORUS ELITE AX', 'Gigabyte',
   'Mainboard B650 mATX cho Ryzen 7000.', 4290000, 14, '/images/products/mb-giga-b650m.webp', TRUE),
  ('10000000-0000-0000-0000-000000000014', '00000000-0000-0000-0000-0000000000c2', 'MB-ASUS-H610M-D4', 'ASUS PRIME H610M-E D4', 'ASUS',
   'Mainboard H610 giá rẻ, dùng RAM DDR4.', 1990000, 20, '/images/products/mb-asus-h610m-d4.webp', TRUE),
  -- RAM
  ('10000000-0000-0000-0000-000000000021', '00000000-0000-0000-0000-0000000000c3', 'RAM-KING-D5-16X2', 'Kingston FURY Beast 32GB (2x16GB) DDR5 5600', 'Kingston',
   'Kit RAM DDR5 32GB bus 5600.', 2690000, 30, '/images/products/ram-king-d5-16x2.webp', TRUE),
  ('10000000-0000-0000-0000-000000000022', '00000000-0000-0000-0000-0000000000c3', 'RAM-CORS-D5-32X2', 'Corsair Vengeance RGB 64GB (2x32GB) DDR5 6000', 'Corsair',
   'Kit RAM DDR5 64GB có LED RGB.', 5490000, 10, '/images/products/ram-cors-d5-32x2.webp', TRUE),
  ('10000000-0000-0000-0000-000000000023', '00000000-0000-0000-0000-0000000000c3', 'RAM-GSK-D4-8X2', 'G.Skill Ripjaws V 16GB (2x8GB) DDR4 3200', 'G.Skill',
   'Kit RAM DDR4 16GB cho cấu hình phổ thông.', 990000, 40, '/images/products/ram-gsk-d4-8x2.webp', TRUE),
  -- GPU
  ('10000000-0000-0000-0000-000000000031', '00000000-0000-0000-0000-0000000000c4', 'GPU-ASUS-4060', 'ASUS Dual GeForce RTX 4060 8GB', 'ASUS',
   'Card đồ họa RTX 4060 cho gaming 1080p.', 7990000, 16, '/images/products/gpu-asus-4060.webp', TRUE),
  ('10000000-0000-0000-0000-000000000032', '00000000-0000-0000-0000-0000000000c4', 'GPU-MSI-4070S', 'MSI GeForce RTX 4070 SUPER 12GB VENTUS 2X', 'MSI',
   'Card đồ họa RTX 4070 SUPER cho gaming 1440p.', 16490000, 7, '/images/products/gpu-msi-4070s.webp', TRUE),
  ('10000000-0000-0000-0000-000000000033', '00000000-0000-0000-0000-0000000000c4', 'GPU-SAP-7800XT', 'Sapphire PULSE Radeon RX 7800 XT 16GB', 'Sapphire',
   'Card đồ họa RX 7800 XT 16GB VRAM.', 13990000, 9, '/images/products/gpu-sap-7800xt.webp', TRUE),
  ('10000000-0000-0000-0000-000000000034', '00000000-0000-0000-0000-0000000000c4', 'GPU-GIGA-3060', 'Gigabyte GeForce RTX 3060 12GB GAMING OC', 'Gigabyte',
   'Mẫu cũ đã ngừng kinh doanh (dùng để demo linh kiện ngừng bán).', 6990000, 3, '/images/products/gpu-giga-3060.webp', FALSE),
  -- STORAGE
  ('10000000-0000-0000-0000-000000000041', '00000000-0000-0000-0000-0000000000c5', 'SSD-SAM-990-1T', 'Samsung 990 PRO 1TB NVMe PCIe 4.0', 'Samsung',
   'SSD NVMe tốc độ đọc 7450 MB/s.', 2790000, 22, '/images/products/ssd-sam-990-1t.webp', TRUE),
  ('10000000-0000-0000-0000-000000000042', '00000000-0000-0000-0000-0000000000c5', 'SSD-WD-SN580-500', 'WD Blue SN580 500GB NVMe', 'WD',
   'SSD NVMe giá tốt cho máy văn phòng.', 1090000, 35, '/images/products/ssd-wd-sn580-500.webp', TRUE),
  ('10000000-0000-0000-0000-000000000043', '00000000-0000-0000-0000-0000000000c5', 'HDD-SEA-2T', 'Seagate BarraCuda 2TB 7200rpm', 'Seagate',
   'Ổ cứng HDD 3.5" lưu trữ dung lượng lớn.', 1490000, 18, '/images/products/hdd-sea-2t.webp', TRUE),
  -- PSU
  ('10000000-0000-0000-0000-000000000051', '00000000-0000-0000-0000-0000000000c6', 'PSU-CM-650-BRZ', 'Cooler Master MWE 650 Bronze V2', 'Cooler Master',
   'Nguồn 650W chuẩn 80 Plus Bronze.', 1390000, 20, '/images/products/psu-cm-650-brz.webp', TRUE),
  ('10000000-0000-0000-0000-000000000052', '00000000-0000-0000-0000-0000000000c6', 'PSU-CORS-850-GLD', 'Corsair RM850e 850W 80 Plus Gold', 'Corsair',
   'Nguồn 850W full modular, chuẩn ATX 3.0.', 2890000, 11, '/images/products/psu-cors-850-gld.webp', TRUE),
  ('10000000-0000-0000-0000-000000000053', '00000000-0000-0000-0000-0000000000c6', 'PSU-DC-500', 'Deepcool PK500D 500W', 'Deepcool',
   'Nguồn 500W cho cấu hình cơ bản.', 990000, 25, '/images/products/psu-dc-500.webp', TRUE),
  -- CASE
  ('10000000-0000-0000-0000-000000000061', '00000000-0000-0000-0000-0000000000c7', 'CASE-NZXT-H5', 'NZXT H5 Flow', 'NZXT',
   'Case mid-tower ATX, mặt lưới thoáng khí.', 2190000, 12, '/images/products/case-nzxt-h5.webp', TRUE),
  ('10000000-0000-0000-0000-000000000062', '00000000-0000-0000-0000-0000000000c7', 'CASE-XIG-AERO', 'Xigmatek Aero mATX', 'Xigmatek',
   'Case mATX nhỏ gọn, giá rẻ.', 690000, 30, '/images/products/case-xig-aero.webp', TRUE),
  -- COOLER
  ('10000000-0000-0000-0000-000000000071', '00000000-0000-0000-0000-0000000000c8', 'COOL-DC-AK400', 'Deepcool AK400', 'Deepcool',
   'Tản nhiệt khí tháp đơn, hỗ trợ Intel và AMD.', 690000, 28, '/images/products/cool-dc-ak400.webp', TRUE),
  ('10000000-0000-0000-0000-000000000072', '00000000-0000-0000-0000-0000000000c8', 'COOL-NZXT-240', 'NZXT Kraken 240 AIO', 'NZXT',
   'Tản nhiệt nước AIO 240mm có màn hình LCD.', 3290000, 6, '/images/products/cool-nzxt-240.webp', TRUE)
ON CONFLICT (sku) DO NOTHING;

-- ---------------------------------------------------------------------------
-- Spec definitions (weak entity của Category, quan hệ Defines)
-- ---------------------------------------------------------------------------
INSERT INTO spec_definitions (category_id, spec_key, value_type, unit, is_filterable)
SELECT c.id, v.spec_key, v.value_type, v.unit, v.is_filterable
FROM (VALUES
  ('CPU', 'socket', 'STRING', NULL, TRUE),
  ('CPU', 'cores', 'NUMBER', NULL, TRUE),
  ('CPU', 'threads', 'NUMBER', NULL, FALSE),
  ('CPU', 'baseClockGHz', 'NUMBER', 'GHz', FALSE),
  ('CPU', 'boostClockGHz', 'NUMBER', 'GHz', FALSE),
  ('CPU', 'tdpW', 'NUMBER', 'W', FALSE),
  ('CPU', 'integratedGraphics', 'BOOLEAN', NULL, TRUE),
  ('MAINBOARD', 'socket', 'STRING', NULL, TRUE),
  ('MAINBOARD', 'chipset', 'STRING', NULL, TRUE),
  ('MAINBOARD', 'ramType', 'STRING', NULL, TRUE),
  ('MAINBOARD', 'ramSlots', 'NUMBER', NULL, FALSE),
  ('MAINBOARD', 'maxRamGB', 'NUMBER', 'GB', FALSE),
  ('MAINBOARD', 'formFactor', 'STRING', NULL, TRUE),
  ('MAINBOARD', 'm2Slots', 'NUMBER', NULL, FALSE),
  ('RAM', 'ramType', 'STRING', NULL, TRUE),
  ('RAM', 'capacityGB', 'NUMBER', 'GB', TRUE),
  ('RAM', 'modules', 'NUMBER', NULL, FALSE),
  ('RAM', 'speedMHz', 'NUMBER', 'MHz', TRUE),
  ('RAM', 'casLatency', 'NUMBER', NULL, FALSE),
  ('GPU', 'chipset', 'STRING', NULL, TRUE),
  ('GPU', 'vramGB', 'NUMBER', 'GB', TRUE),
  ('GPU', 'tdpW', 'NUMBER', 'W', FALSE),
  ('GPU', 'lengthMm', 'NUMBER', 'mm', FALSE),
  ('GPU', 'recommendedPsuW', 'NUMBER', 'W', FALSE),
  ('STORAGE', 'type', 'STRING', NULL, TRUE),
  ('STORAGE', 'interface', 'STRING', NULL, TRUE),
  ('STORAGE', 'capacityGB', 'NUMBER', 'GB', TRUE),
  ('STORAGE', 'readMBps', 'NUMBER', 'MB/s', FALSE),
  ('STORAGE', 'writeMBps', 'NUMBER', 'MB/s', FALSE),
  ('STORAGE', 'rpm', 'NUMBER', 'rpm', FALSE),
  ('PSU', 'wattage', 'NUMBER', 'W', TRUE),
  ('PSU', 'efficiency', 'STRING', NULL, TRUE),
  ('PSU', 'modular', 'STRING', NULL, TRUE),
  ('CASE', 'type', 'STRING', NULL, TRUE),
  ('CASE', 'formFactors', 'LIST', NULL, TRUE),
  ('CASE', 'maxGpuLengthMm', 'NUMBER', 'mm', FALSE),
  ('CASE', 'maxCoolerHeightMm', 'NUMBER', 'mm', FALSE),
  ('COOLER', 'type', 'STRING', NULL, TRUE),
  ('COOLER', 'radiatorMm', 'NUMBER', 'mm', FALSE),
  ('COOLER', 'sockets', 'LIST', NULL, TRUE),
  ('COOLER', 'heightMm', 'NUMBER', 'mm', FALSE),
  ('COOLER', 'maxTdpW', 'NUMBER', 'W', FALSE)
) AS v(category_code, spec_key, value_type, unit, is_filterable)
JOIN categories c ON c.code = v.category_code
ON CONFLICT (category_id, spec_key) DO NOTHING;

-- ---------------------------------------------------------------------------
-- Product spec values (quan hệ Has_value)
-- Viết dạng JSON theo từng SKU cho dễ đọc rồi tách thành từng dòng.
-- Mảng JSON (LIST) được lưu thành chuỗi các phần tử cách nhau bởi dấu phẩy.
-- ---------------------------------------------------------------------------
INSERT INTO product_spec_values (product_id, category_id, spec_key, value)
SELECT p.id, p.category_id, kv.key,
       CASE jsonb_typeof(kv.value)
           WHEN 'array' THEN (SELECT string_agg(e, ',') FROM jsonb_array_elements_text(kv.value) AS e)
           ELSE kv.value #>> '{}'
       END
FROM (VALUES
  ('CPU-INT-14400F', '{"socket": "LGA1700", "cores": 10, "threads": 16, "baseClockGHz": 2.5, "boostClockGHz": 4.7, "tdpW": 65, "integratedGraphics": false}'),
  ('CPU-INT-14700K', '{"socket": "LGA1700", "cores": 20, "threads": 28, "baseClockGHz": 3.4, "boostClockGHz": 5.6, "tdpW": 125, "integratedGraphics": true}'),
  ('CPU-AMD-7600', '{"socket": "AM5", "cores": 6, "threads": 12, "baseClockGHz": 3.8, "boostClockGHz": 5.1, "tdpW": 65, "integratedGraphics": true}'),
  ('CPU-AMD-7800X3D', '{"socket": "AM5", "cores": 8, "threads": 16, "baseClockGHz": 4.2, "boostClockGHz": 5.0, "tdpW": 120, "integratedGraphics": true}'),
  ('MB-ASUS-B760M-D5', '{"socket": "LGA1700", "chipset": "B760", "ramType": "DDR5", "ramSlots": 4, "maxRamGB": 192, "formFactor": "mATX", "m2Slots": 2}'),
  ('MB-MSI-Z790-D5', '{"socket": "LGA1700", "chipset": "Z790", "ramType": "DDR5", "ramSlots": 4, "maxRamGB": 192, "formFactor": "ATX", "m2Slots": 4}'),
  ('MB-GIGA-B650M', '{"socket": "AM5", "chipset": "B650", "ramType": "DDR5", "ramSlots": 4, "maxRamGB": 192, "formFactor": "mATX", "m2Slots": 2}'),
  ('MB-ASUS-H610M-D4', '{"socket": "LGA1700", "chipset": "H610", "ramType": "DDR4", "ramSlots": 2, "maxRamGB": 64, "formFactor": "mATX", "m2Slots": 1}'),
  ('RAM-KING-D5-16X2', '{"ramType": "DDR5", "capacityGB": 32, "modules": 2, "speedMHz": 5600, "casLatency": 40}'),
  ('RAM-CORS-D5-32X2', '{"ramType": "DDR5", "capacityGB": 64, "modules": 2, "speedMHz": 6000, "casLatency": 30}'),
  ('RAM-GSK-D4-8X2', '{"ramType": "DDR4", "capacityGB": 16, "modules": 2, "speedMHz": 3200, "casLatency": 16}'),
  ('GPU-ASUS-4060', '{"chipset": "RTX 4060", "vramGB": 8, "tdpW": 115, "lengthMm": 227, "recommendedPsuW": 550}'),
  ('GPU-MSI-4070S', '{"chipset": "RTX 4070 SUPER", "vramGB": 12, "tdpW": 220, "lengthMm": 242, "recommendedPsuW": 650}'),
  ('GPU-SAP-7800XT', '{"chipset": "RX 7800 XT", "vramGB": 16, "tdpW": 263, "lengthMm": 280, "recommendedPsuW": 700}'),
  ('GPU-GIGA-3060', '{"chipset": "RTX 3060", "vramGB": 12, "tdpW": 170, "lengthMm": 282, "recommendedPsuW": 550}'),
  ('SSD-SAM-990-1T', '{"type": "NVMe", "interface": "M.2 PCIe 4.0", "capacityGB": 1000, "readMBps": 7450, "writeMBps": 6900}'),
  ('SSD-WD-SN580-500', '{"type": "NVMe", "interface": "M.2 PCIe 4.0", "capacityGB": 500, "readMBps": 4000, "writeMBps": 3600}'),
  ('HDD-SEA-2T', '{"type": "HDD", "interface": "SATA III", "capacityGB": 2000, "rpm": 7200}'),
  ('PSU-CM-650-BRZ', '{"wattage": 650, "efficiency": "80 Plus Bronze", "modular": "Non-modular"}'),
  ('PSU-CORS-850-GLD', '{"wattage": 850, "efficiency": "80 Plus Gold", "modular": "Full-modular"}'),
  ('PSU-DC-500', '{"wattage": 500, "efficiency": "80 Plus Bronze", "modular": "Non-modular"}'),
  ('CASE-NZXT-H5', '{"type": "Mid Tower", "formFactors": ["ATX", "mATX", "Mini-ITX"], "maxGpuLengthMm": 365, "maxCoolerHeightMm": 165}'),
  ('CASE-XIG-AERO', '{"type": "Mini Tower", "formFactors": ["mATX", "Mini-ITX"], "maxGpuLengthMm": 260, "maxCoolerHeightMm": 150}'),
  ('COOL-DC-AK400', '{"type": "Air", "sockets": ["LGA1700", "AM5", "AM4"], "heightMm": 155, "maxTdpW": 220}'),
  ('COOL-NZXT-240', '{"type": "AIO", "radiatorMm": 240, "sockets": ["LGA1700", "AM5", "AM4"], "heightMm": 52, "maxTdpW": 250}')
) AS s(sku, specs)
JOIN products p ON p.sku = s.sku
CROSS JOIN LATERAL jsonb_each(s.specs::jsonb) AS kv
ON CONFLICT (product_id, category_id, spec_key) DO NOTHING;

-- ---------------------------------------------------------------------------
-- Compatibility rules và quan hệ Checks (rule_specs)
-- ---------------------------------------------------------------------------
INSERT INTO compatibility_rules (id, name, severity, parameters, is_active) VALUES
  ('20000000-0000-0000-0000-000000000001', 'CPU_MAINBOARD_SOCKET', 'WARNING',
   '{"type": "MATCH", "label": "Socket CPU và mainboard", "left": {"category": "CPU", "spec": "socket"}, "right": {"category": "MAINBOARD", "spec": "socket"}}', TRUE),
  ('20000000-0000-0000-0000-000000000002', 'RAM_MAINBOARD_TYPE', 'WARNING',
   '{"type": "MATCH", "label": "Loại RAM và mainboard", "left": {"category": "RAM", "spec": "ramType"}, "right": {"category": "MAINBOARD", "spec": "ramType"}}', TRUE),
  ('20000000-0000-0000-0000-000000000003', 'PSU_WATTAGE', 'WARNING',
   '{"type": "AT_LEAST", "label": "Công suất nguồn so với mức khuyến nghị của GPU", "unit": "W", "left": {"category": "PSU", "spec": "wattage"}, "right": {"category": "GPU", "spec": "recommendedPsuW"}}', TRUE)
ON CONFLICT (name) DO NOTHING;

INSERT INTO rule_specs (rule_id, category_id, spec_key)
SELECT r.id, c.id, v.spec_key
FROM (VALUES
  ('CPU_MAINBOARD_SOCKET', 'CPU', 'socket'),
  ('CPU_MAINBOARD_SOCKET', 'MAINBOARD', 'socket'),
  ('RAM_MAINBOARD_TYPE', 'RAM', 'ramType'),
  ('RAM_MAINBOARD_TYPE', 'MAINBOARD', 'ramType'),
  ('PSU_WATTAGE', 'PSU', 'wattage'),
  ('PSU_WATTAGE', 'GPU', 'recommendedPsuW')
) AS v(rule_name, category_code, spec_key)
JOIN compatibility_rules r ON r.name = v.rule_name
JOIN categories c ON c.code = v.category_code
ON CONFLICT DO NOTHING;

-- ---------------------------------------------------------------------------
-- Promotion mẫu
-- ---------------------------------------------------------------------------
INSERT INTO promotions (id, code, discount_value, usage_limit, valid_until) VALUES
  ('30000000-0000-0000-0000-000000000001', 'WELCOME100K', 100000, 100, '2027-12-31T23:59:59+07:00')
ON CONFLICT (code) DO NOTHING;
