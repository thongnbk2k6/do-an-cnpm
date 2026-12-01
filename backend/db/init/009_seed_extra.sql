-- Seed bổ sung: Màn hình + Gear (bàn phím, chuột, tai nghe), thêm linh kiện và PC lắp sẵn (combo).
-- Chạy sau 008 vì cần bảng combos. Idempotent (ON CONFLICT DO NOTHING) nên chạy lại an toàn.
-- Áp dụng cho volume đang có:
--   docker exec -i smart_pc_builder-database-1 psql -U smartpc -d smart_pc_builder < backend/db/init/009_seed_extra.sql

-- ---------------------------------------------------------------------------
-- Categories mới (không bắt buộc trong build)
-- ---------------------------------------------------------------------------
INSERT INTO categories (id, code, name, is_required) VALUES
  ('00000000-0000-0000-0000-0000000000c9', 'MONITOR',  'Màn hình', FALSE),
  ('00000000-0000-0000-0000-0000000000ca', 'KEYBOARD', 'Bàn phím', FALSE),
  ('00000000-0000-0000-0000-0000000000cb', 'MOUSE',    'Chuột',    FALSE),
  ('00000000-0000-0000-0000-0000000000cc', 'HEADSET',  'Tai nghe', FALSE)
ON CONFLICT (code) DO NOTHING;

INSERT INTO spec_definitions (category_id, spec_key, value_type, unit, is_filterable)
SELECT c.id, v.spec_key, v.value_type, v.unit, v.is_filterable
FROM (VALUES
  ('MONITOR', 'sizeInch', 'NUMBER', 'inch', TRUE),
  ('MONITOR', 'resolution', 'STRING', NULL, TRUE),
  ('MONITOR', 'refreshHz', 'NUMBER', 'Hz', TRUE),
  ('MONITOR', 'panel', 'STRING', NULL, TRUE),
  ('MONITOR', 'responseMs', 'NUMBER', 'ms', FALSE),
  ('KEYBOARD', 'layout', 'STRING', NULL, TRUE),
  ('KEYBOARD', 'switchType', 'STRING', NULL, TRUE),
  ('KEYBOARD', 'connection', 'STRING', NULL, TRUE),
  ('KEYBOARD', 'rgb', 'BOOLEAN', NULL, FALSE),
  ('MOUSE', 'dpi', 'NUMBER', NULL, TRUE),
  ('MOUSE', 'weightG', 'NUMBER', 'g', FALSE),
  ('MOUSE', 'connection', 'STRING', NULL, TRUE),
  ('MOUSE', 'sensor', 'STRING', NULL, FALSE),
  ('HEADSET', 'connection', 'STRING', NULL, TRUE),
  ('HEADSET', 'driverMm', 'NUMBER', 'mm', FALSE),
  ('HEADSET', 'microphone', 'BOOLEAN', NULL, FALSE),
  ('HEADSET', 'surround', 'STRING', NULL, TRUE)
) AS v(category_code, spec_key, value_type, unit, is_filterable)
JOIN categories c ON c.code = v.category_code
ON CONFLICT (category_id, spec_key) DO NOTHING;

-- ---------------------------------------------------------------------------
-- Products (category tra theo code để không phụ thuộc id)
-- ---------------------------------------------------------------------------
INSERT INTO products (id, category_id, sku, name, brand, description, price, stock_quantity, image_url, is_active)
SELECT v.id::uuid, c.id, v.sku, v.name, v.brand, v.description, v.price, v.qty, v.image_url, TRUE
FROM (VALUES
  -- CPU
  ('10000000-0000-0000-0000-000000000101', 'CPU', 'CPU-AMD-5600', 'AMD Ryzen 5 5600', 'AMD',
   'CPU 6 nhân 12 luồng nền tảng AM4, giá tốt cho gaming phổ thông.', 2890000, 30, '/images/products/cpu-amd-5600.webp'),
  ('10000000-0000-0000-0000-000000000102', 'CPU', 'CPU-INT-12100', 'Intel Core i3-12100', 'Intel',
   'CPU 4 nhân 8 luồng có đồ họa tích hợp, phù hợp máy văn phòng.', 2490000, 30, '/images/products/cpu-int-12100.webp'),
  ('10000000-0000-0000-0000-000000000103', 'CPU', 'CPU-AMD-7950X', 'AMD Ryzen 9 7950X', 'AMD',
   'CPU 16 nhân 32 luồng cho đồ họa, render và workstation.', 14990000, 8, '/images/products/cpu-amd-7950x.webp'),
  ('10000000-0000-0000-0000-000000000104', 'CPU', 'CPU-INT-14900K', 'Intel Core i9-14900K', 'Intel',
   'CPU 24 nhân 32 luồng, xung boost 6.0GHz cho máy cao cấp.', 13990000, 8, '/images/products/cpu-int-14900k.webp'),
  -- MAINBOARD
  ('10000000-0000-0000-0000-000000000111', 'MAINBOARD', 'MB-MSI-B550-D4', 'MSI B550M PRO-VDH WIFI', 'MSI',
   'Mainboard B550 mATX cho Ryzen AM4, RAM DDR4, có Wi-Fi.', 2390000, 20, '/images/products/mb-msi-b550-d4.webp'),
  ('10000000-0000-0000-0000-000000000112', 'MAINBOARD', 'MB-ASUS-X670E-D5', 'ASUS ROG STRIX X670E-E GAMING WIFI', 'ASUS',
   'Mainboard X670E ATX cao cấp cho Ryzen 7000/9000, PCIe 5.0.', 10990000, 8, '/images/products/mb-asus-x670e-d5.webp'),
  -- RAM
  ('10000000-0000-0000-0000-000000000121', 'RAM', 'RAM-KING-D4-16X2', 'Kingston FURY Beast 32GB (2x16GB) DDR4 3200', 'Kingston',
   'Kit RAM DDR4 32GB cho nền tảng AM4 và Intel DDR4.', 1690000, 30, '/images/products/ram-king-d4-16x2.webp'),
  ('10000000-0000-0000-0000-000000000122', 'RAM', 'RAM-CORS-D5-48X2', 'Corsair Vengeance 96GB (2x48GB) DDR5 6000', 'Corsair',
   'Kit RAM DDR5 96GB cho workstation và AI.', 8490000, 10, '/images/products/ram-cors-d5-48x2.webp'),
  -- GPU
  ('10000000-0000-0000-0000-000000000131', 'GPU', 'GPU-GIGA-4060TI', 'Gigabyte GeForce RTX 4060 Ti 16GB GAMING OC', 'Gigabyte',
   'RTX 4060 Ti 16GB VRAM, phù hợp streaming và AI cơ bản.', 12490000, 10, '/images/products/gpu-giga-4060ti.webp'),
  ('10000000-0000-0000-0000-000000000132', 'GPU', 'GPU-ASUS-4080S', 'ASUS TUF Gaming GeForce RTX 4080 SUPER 16GB', 'ASUS',
   'Card đồ họa RTX 4080 SUPER cho gaming 4K.', 29990000, 6, '/images/products/gpu-asus-4080s.webp'),
  ('10000000-0000-0000-0000-000000000133', 'GPU', 'GPU-MSI-4090', 'MSI GeForce RTX 4090 SUPRIM X 24GB', 'MSI',
   'Card đồ họa đầu bảng 24GB VRAM cho AI và 4K.', 54990000, 4, '/images/products/gpu-msi-4090.webp'),
  -- STORAGE
  ('10000000-0000-0000-0000-000000000141', 'STORAGE', 'SSD-SAM-990-2T', 'Samsung 990 PRO 2TB NVMe PCIe 4.0', 'Samsung',
   'SSD NVMe 2TB tốc độ cao cho dữ liệu lớn.', 4590000, 15, '/images/products/ssd-sam-990-2t.webp'),
  ('10000000-0000-0000-0000-000000000142', 'STORAGE', 'SSD-KING-NV2-1T', 'Kingston NV2 1TB NVMe PCIe 4.0', 'Kingston',
   'SSD NVMe 1TB giá tốt.', 1390000, 40, '/images/products/ssd-king-nv2-1t.webp'),
  -- PSU
  ('10000000-0000-0000-0000-000000000151', 'PSU', 'PSU-MSI-750-GLD', 'MSI MAG A750GL PCIE5 750W 80 Plus Gold', 'MSI',
   'Nguồn 750W chuẩn Gold, hỗ trợ ATX 3.0.', 2190000, 20, '/images/products/psu-msi-750-gld.webp'),
  ('10000000-0000-0000-0000-000000000152', 'PSU', 'PSU-CORS-1000-GLD', 'Corsair RM1000x 1000W 80 Plus Gold', 'Corsair',
   'Nguồn 1000W full modular cho card đồ họa cao cấp.', 4690000, 10, '/images/products/psu-cors-1000-gld.webp'),
  -- CASE
  ('10000000-0000-0000-0000-000000000161', 'CASE', 'CASE-LIAN-O11', 'Lian Li O11 Dynamic EVO', 'Lian Li',
   'Case mid-tower kính cường lực, hỗ trợ card dài và tản 360mm.', 3890000, 10, '/images/products/case-lian-o11.webp'),
  ('10000000-0000-0000-0000-000000000162', 'CASE', 'CASE-CM-Q300L', 'Cooler Master MasterBox Q300L', 'Cooler Master',
   'Case mATX nhỏ gọn, giá rẻ.', 990000, 30, '/images/products/case-cm-q300l.webp'),
  -- COOLER
  ('10000000-0000-0000-0000-000000000171', 'COOLER', 'COOL-CORS-360', 'Corsair iCUE H150i ELITE 360mm', 'Corsair',
   'Tản nhiệt nước AIO 360mm cho CPU cao cấp.', 4290000, 10, '/images/products/cool-cors-360.webp'),
  ('10000000-0000-0000-0000-000000000172', 'COOLER', 'COOL-ID-SE224', 'ID-COOLING SE-224-XTS', 'ID-COOLING',
   'Tản nhiệt khí tháp đơn giá rẻ.', 450000, 40, '/images/products/cool-id-se224.webp'),
  -- MONITOR
  ('10000000-0000-0000-0000-000000000201', 'MONITOR', 'MON-AOC-24B2', 'AOC 24B2XH 24" IPS 75Hz', 'AOC',
   'Màn hình 24 inch Full HD cho văn phòng, học tập.', 2190000, 25, '/images/products/mon-aoc-24b2.webp'),
  ('10000000-0000-0000-0000-000000000202', 'MONITOR', 'MON-LG-24GN65', 'LG UltraGear 24GN65R 24" IPS 144Hz', 'LG',
   'Màn hình gaming 24 inch Full HD 144Hz.', 3290000, 20, '/images/products/mon-lg-24gn65.webp'),
  ('10000000-0000-0000-0000-000000000203', 'MONITOR', 'MON-ASUS-VG27AQ3A', 'ASUS TUF Gaming VG27AQ3A 27" 2K 180Hz', 'ASUS',
   'Màn hình gaming 27 inch 2K 180Hz tấm nền IPS.', 5990000, 15, '/images/products/mon-asus-vg27aq3a.webp'),
  ('10000000-0000-0000-0000-000000000204', 'MONITOR', 'MON-SAM-G5', 'Samsung Odyssey G5 27" 2K 165Hz cong', 'Samsung',
   'Màn hình cong 27 inch 2K 165Hz.', 6490000, 12, '/images/products/mon-sam-g5.webp'),
  ('10000000-0000-0000-0000-000000000205', 'MONITOR', 'MON-DELL-U2724D', 'Dell UltraSharp U2724D 27" 2K IPS', 'Dell',
   'Màn hình đồ họa 27 inch 2K, độ chính xác màu cao.', 9490000, 8, '/images/products/mon-dell-u2724d.webp'),
  -- KEYBOARD
  ('10000000-0000-0000-0000-000000000211', 'KEYBOARD', 'KB-DARE-EK87', 'DareU EK87 TKL', 'DareU',
   'Bàn phím cơ TKL giá rẻ.', 590000, 40, '/images/products/kb-dare-ek87.webp'),
  ('10000000-0000-0000-0000-000000000212', 'KEYBOARD', 'KB-AKKO-3087', 'AKKO 3087 v2 Tokyo', 'AKKO',
   'Bàn phím cơ TKL keycap PBT Dye-sub.', 1290000, 25, '/images/products/kb-akko-3087.webp'),
  ('10000000-0000-0000-0000-000000000213', 'KEYBOARD', 'KB-KEY-K8PRO', 'Keychron K8 Pro', 'Keychron',
   'Bàn phím cơ không dây TKL, hot-swap, hỗ trợ QMK/VIA.', 2690000, 15, '/images/products/kb-key-k8pro.webp'),
  ('10000000-0000-0000-0000-000000000214', 'KEYBOARD', 'KB-LOGI-GPROX', 'Logitech G Pro X TKL Lightspeed', 'Logitech',
   'Bàn phím gaming không dây TKL dành cho esports.', 4290000, 10, '/images/products/kb-logi-gprox.webp'),
  ('10000000-0000-0000-0000-000000000215', 'KEYBOARD', 'KB-RAZER-BWV4', 'Razer BlackWidow V4', 'Razer',
   'Bàn phím cơ fullsize có phím macro và RGB.', 4490000, 10, '/images/products/kb-razer-bwv4.webp'),
  -- MOUSE
  ('10000000-0000-0000-0000-000000000221', 'MOUSE', 'MS-LOGI-G102', 'Logitech G102 Lightsync', 'Logitech',
   'Chuột gaming có dây giá rẻ, LED RGB.', 399000, 50, '/images/products/ms-logi-g102.webp'),
  ('10000000-0000-0000-0000-000000000222', 'MOUSE', 'MS-DARE-EM901X', 'DareU EM901X Wireless', 'DareU',
   'Chuột không dây nhẹ, pin sạc.', 690000, 30, '/images/products/ms-dare-em901x.webp'),
  ('10000000-0000-0000-0000-000000000223', 'MOUSE', 'MS-ZOWIE-EC2C', 'Zowie EC2-C', 'Zowie',
   'Chuột esports công thái học cho tay phải.', 1590000, 15, '/images/products/ms-zowie-ec2c.webp'),
  ('10000000-0000-0000-0000-000000000224', 'MOUSE', 'MS-RAZER-DAV3', 'Razer DeathAdder V3', 'Razer',
   'Chuột gaming siêu nhẹ cảm biến 30K.', 1790000, 15, '/images/products/ms-razer-dav3.webp'),
  ('10000000-0000-0000-0000-000000000225', 'MOUSE', 'MS-LOGI-GPXS2', 'Logitech G Pro X Superlight 2', 'Logitech',
   'Chuột không dây 60g dành cho esports.', 3290000, 12, '/images/products/ms-logi-gpxs2.webp'),
  -- HEADSET
  ('10000000-0000-0000-0000-000000000231', 'HEADSET', 'HS-RAZER-BSV2X', 'Razer BlackShark V2 X', 'Razer',
   'Tai nghe gaming có dây, âm thanh vòm 7.1.', 1190000, 25, '/images/products/hs-razer-bsv2x.webp'),
  ('10000000-0000-0000-0000-000000000232', 'HEADSET', 'HS-SS-NOVA1', 'SteelSeries Arctis Nova 1', 'SteelSeries',
   'Tai nghe gaming nhẹ, đa nền tảng.', 1290000, 20, '/images/products/hs-ss-nova1.webp'),
  ('10000000-0000-0000-0000-000000000233', 'HEADSET', 'HS-HYPX-CLOUD2', 'HyperX Cloud II', 'HyperX',
   'Tai nghe gaming quốc dân, đệm tai êm.', 1990000, 20, '/images/products/hs-hypx-cloud2.webp'),
  ('10000000-0000-0000-0000-000000000234', 'HEADSET', 'HS-LOGI-GPROX2', 'Logitech G Pro X 2 Lightspeed', 'Logitech',
   'Tai nghe không dây cao cấp driver graphene.', 5490000, 8, '/images/products/hs-logi-gprox2.webp')
) AS v(id, category_code, sku, name, brand, description, price, qty, image_url)
JOIN categories c ON c.code = v.category_code
ON CONFLICT (sku) DO NOTHING;

-- ---------------------------------------------------------------------------
-- Thông số (quan hệ Has_value). Mảng JSON lưu thành chuỗi cách nhau bởi dấu phẩy.
-- ---------------------------------------------------------------------------
INSERT INTO product_spec_values (product_id, category_id, spec_key, value)
SELECT p.id, p.category_id, kv.key,
       CASE jsonb_typeof(kv.value)
           WHEN 'array' THEN (SELECT string_agg(e, ',') FROM jsonb_array_elements_text(kv.value) AS e)
           ELSE kv.value #>> '{}'
       END
FROM (VALUES
  ('CPU-AMD-5600', '{"socket": "AM4", "cores": 6, "threads": 12, "baseClockGHz": 3.5, "boostClockGHz": 4.4, "tdpW": 65, "integratedGraphics": false}'),
  ('CPU-INT-12100', '{"socket": "LGA1700", "cores": 4, "threads": 8, "baseClockGHz": 3.3, "boostClockGHz": 4.3, "tdpW": 60, "integratedGraphics": true}'),
  ('CPU-AMD-7950X', '{"socket": "AM5", "cores": 16, "threads": 32, "baseClockGHz": 4.5, "boostClockGHz": 5.7, "tdpW": 170, "integratedGraphics": true}'),
  ('CPU-INT-14900K', '{"socket": "LGA1700", "cores": 24, "threads": 32, "baseClockGHz": 3.2, "boostClockGHz": 6.0, "tdpW": 125, "integratedGraphics": true}'),
  ('MB-MSI-B550-D4', '{"socket": "AM4", "chipset": "B550", "ramType": "DDR4", "ramSlots": 4, "maxRamGB": 128, "formFactor": "mATX", "m2Slots": 2}'),
  ('MB-ASUS-X670E-D5', '{"socket": "AM5", "chipset": "X670E", "ramType": "DDR5", "ramSlots": 4, "maxRamGB": 192, "formFactor": "ATX", "m2Slots": 4}'),
  ('RAM-KING-D4-16X2', '{"ramType": "DDR4", "capacityGB": 32, "modules": 2, "speedMHz": 3200, "casLatency": 16}'),
  ('RAM-CORS-D5-48X2', '{"ramType": "DDR5", "capacityGB": 96, "modules": 2, "speedMHz": 6000, "casLatency": 30}'),
  ('GPU-GIGA-4060TI', '{"chipset": "RTX 4060 Ti", "vramGB": 16, "tdpW": 165, "lengthMm": 281, "recommendedPsuW": 550}'),
  ('GPU-ASUS-4080S', '{"chipset": "RTX 4080 SUPER", "vramGB": 16, "tdpW": 320, "lengthMm": 348, "recommendedPsuW": 850}'),
  ('GPU-MSI-4090', '{"chipset": "RTX 4090", "vramGB": 24, "tdpW": 450, "lengthMm": 336, "recommendedPsuW": 1000}'),
  ('SSD-SAM-990-2T', '{"type": "NVMe", "interface": "M.2 PCIe 4.0", "capacityGB": 2000, "readMBps": 7450, "writeMBps": 6900}'),
  ('SSD-KING-NV2-1T', '{"type": "NVMe", "interface": "M.2 PCIe 4.0", "capacityGB": 1000, "readMBps": 3500, "writeMBps": 2100}'),
  ('PSU-MSI-750-GLD', '{"wattage": 750, "efficiency": "80 Plus Gold", "modular": "Non-modular"}'),
  ('PSU-CORS-1000-GLD', '{"wattage": 1000, "efficiency": "80 Plus Gold", "modular": "Full-modular"}'),
  ('CASE-LIAN-O11', '{"type": "Mid Tower", "formFactors": ["ATX", "mATX", "Mini-ITX"], "maxGpuLengthMm": 422, "maxCoolerHeightMm": 167}'),
  ('CASE-CM-Q300L', '{"type": "Mini Tower", "formFactors": ["mATX", "Mini-ITX"], "maxGpuLengthMm": 360, "maxCoolerHeightMm": 157}'),
  ('COOL-CORS-360', '{"type": "AIO", "radiatorMm": 360, "sockets": ["LGA1700", "AM5", "AM4"], "heightMm": 52, "maxTdpW": 300}'),
  ('COOL-ID-SE224', '{"type": "Air", "sockets": ["LGA1700", "AM5", "AM4"], "heightMm": 154, "maxTdpW": 200}'),
  ('MON-AOC-24B2', '{"sizeInch": 24, "resolution": "1920x1080", "refreshHz": 75, "panel": "IPS", "responseMs": 4}'),
  ('MON-LG-24GN65', '{"sizeInch": 24, "resolution": "1920x1080", "refreshHz": 144, "panel": "IPS", "responseMs": 1}'),
  ('MON-ASUS-VG27AQ3A', '{"sizeInch": 27, "resolution": "2560x1440", "refreshHz": 180, "panel": "IPS", "responseMs": 1}'),
  ('MON-SAM-G5', '{"sizeInch": 27, "resolution": "2560x1440", "refreshHz": 165, "panel": "VA", "responseMs": 1}'),
  ('MON-DELL-U2724D', '{"sizeInch": 27, "resolution": "2560x1440", "refreshHz": 120, "panel": "IPS", "responseMs": 5}'),
  ('KB-DARE-EK87', '{"layout": "TKL", "switchType": "Blue (clicky)", "connection": "Có dây", "rgb": false}'),
  ('KB-AKKO-3087', '{"layout": "TKL", "switchType": "Akko Pink (linear)", "connection": "Có dây", "rgb": false}'),
  ('KB-KEY-K8PRO', '{"layout": "TKL", "switchType": "Gateron Brown (tactile)", "connection": "Không dây", "rgb": true}'),
  ('KB-LOGI-GPROX', '{"layout": "TKL", "switchType": "GX Brown (tactile)", "connection": "Không dây", "rgb": true}'),
  ('KB-RAZER-BWV4', '{"layout": "Fullsize", "switchType": "Razer Green (clicky)", "connection": "Có dây", "rgb": true}'),
  ('MS-LOGI-G102', '{"dpi": 8000, "weightG": 85, "connection": "Có dây", "sensor": "Mercury"}'),
  ('MS-DARE-EM901X', '{"dpi": 16000, "weightG": 68, "connection": "Không dây", "sensor": "PAW3335"}'),
  ('MS-ZOWIE-EC2C', '{"dpi": 3200, "weightG": 73, "connection": "Có dây", "sensor": "PMW3360"}'),
  ('MS-RAZER-DAV3', '{"dpi": 30000, "weightG": 59, "connection": "Có dây", "sensor": "Focus Pro 30K"}'),
  ('MS-LOGI-GPXS2', '{"dpi": 32000, "weightG": 60, "connection": "Không dây", "sensor": "HERO 2"}'),
  ('HS-RAZER-BSV2X', '{"connection": "Có dây", "driverMm": 50, "microphone": true, "surround": "7.1"}'),
  ('HS-SS-NOVA1', '{"connection": "Có dây", "driverMm": 40, "microphone": true, "surround": "Stereo"}'),
  ('HS-HYPX-CLOUD2', '{"connection": "Có dây", "driverMm": 53, "microphone": true, "surround": "7.1"}'),
  ('HS-LOGI-GPROX2', '{"connection": "Không dây", "driverMm": 50, "microphone": true, "surround": "DTS Headphone:X 2.0"}')
) AS s(sku, specs)
JOIN products p ON p.sku = s.sku
CROSS JOIN LATERAL jsonb_each(s.specs::jsonb) AS kv
ON CONFLICT (product_id, category_id, spec_key) DO NOTHING;

-- ---------------------------------------------------------------------------
-- PC lắp sẵn (Combo + quan hệ Consists_of). Mọi combo đều qua 3 rule tương thích trong seed 006.
-- use_case dùng enum Purpose: OFFICE, DEV, GAMING, STREAMING, WORKSTATION, AI.
-- ---------------------------------------------------------------------------
INSERT INTO combos (id, name, description, use_case, is_active) VALUES
  ('50000000-0000-0000-0000-000000000001', 'PC Văn phòng i3 12100',
   'Cấu hình văn phòng, học online, dùng đồ họa tích hợp, tiết kiệm điện.', 'OFFICE', TRUE),
  ('50000000-0000-0000-0000-000000000002', 'PC Học tập & Lập trình Ryzen 5 7600',
   'Đủ mạnh cho IDE, Docker, máy ảo nhẹ; nền tảng AM5 dễ nâng cấp.', 'DEV', TRUE),
  ('50000000-0000-0000-0000-000000000003', 'PC Gaming 1080p Ryzen 5 5600 + RTX 4060',
   'Chơi mượt eSports và game AAA ở 1080p, giá tốt.', 'GAMING', TRUE),
  ('50000000-0000-0000-0000-000000000004', 'PC Gaming 2K i5 14400F + RTX 4070 SUPER',
   'Chơi game 2K thiết lập cao, khung hình ổn định.', 'GAMING', TRUE),
  ('50000000-0000-0000-0000-000000000005', 'PC Gaming 4K i7 14700K + RTX 4080 SUPER',
   'Cấu hình cao cấp cho 4K và màn hình tần số quét cao.', 'GAMING', TRUE),
  ('50000000-0000-0000-0000-000000000006', 'PC Streaming i7 14700K + RTX 4060 Ti 16GB',
   'Vừa chơi game vừa livestream, encoder NVENC, RAM 64GB.', 'STREAMING', TRUE),
  ('50000000-0000-0000-0000-000000000007', 'PC Đồ họa Ryzen 9 7950X + RX 7800 XT',
   'Render, dựng video, thiết kế 3D với 16 nhân và 96GB RAM.', 'WORKSTATION', TRUE),
  ('50000000-0000-0000-0000-000000000008', 'PC AI / Deep Learning i9 14900K + RTX 4090',
   'Huấn luyện và chạy mô hình AI cục bộ với 24GB VRAM.', 'AI', TRUE)
ON CONFLICT (id) DO NOTHING;

INSERT INTO combo_items (combo_id, product_id, quantity)
SELECT v.combo_id::uuid, p.id, 1
FROM (VALUES
  ('50000000-0000-0000-0000-000000000001', 'CPU-INT-12100'),
  ('50000000-0000-0000-0000-000000000001', 'MB-ASUS-H610M-D4'),
  ('50000000-0000-0000-0000-000000000001', 'RAM-GSK-D4-8X2'),
  ('50000000-0000-0000-0000-000000000001', 'SSD-WD-SN580-500'),
  ('50000000-0000-0000-0000-000000000001', 'PSU-DC-500'),
  ('50000000-0000-0000-0000-000000000001', 'CASE-CM-Q300L'),

  ('50000000-0000-0000-0000-000000000002', 'CPU-AMD-7600'),
  ('50000000-0000-0000-0000-000000000002', 'MB-GIGA-B650M'),
  ('50000000-0000-0000-0000-000000000002', 'RAM-KING-D5-16X2'),
  ('50000000-0000-0000-0000-000000000002', 'SSD-SAM-990-1T'),
  ('50000000-0000-0000-0000-000000000002', 'PSU-CM-650-BRZ'),
  ('50000000-0000-0000-0000-000000000002', 'CASE-CM-Q300L'),
  ('50000000-0000-0000-0000-000000000002', 'COOL-ID-SE224'),

  ('50000000-0000-0000-0000-000000000003', 'CPU-AMD-5600'),
  ('50000000-0000-0000-0000-000000000003', 'MB-MSI-B550-D4'),
  ('50000000-0000-0000-0000-000000000003', 'RAM-KING-D4-16X2'),
  ('50000000-0000-0000-0000-000000000003', 'GPU-ASUS-4060'),
  ('50000000-0000-0000-0000-000000000003', 'SSD-KING-NV2-1T'),
  ('50000000-0000-0000-0000-000000000003', 'PSU-CM-650-BRZ'),
  ('50000000-0000-0000-0000-000000000003', 'CASE-CM-Q300L'),
  ('50000000-0000-0000-0000-000000000003', 'COOL-ID-SE224'),

  ('50000000-0000-0000-0000-000000000004', 'CPU-INT-14400F'),
  ('50000000-0000-0000-0000-000000000004', 'MB-ASUS-B760M-D5'),
  ('50000000-0000-0000-0000-000000000004', 'RAM-KING-D5-16X2'),
  ('50000000-0000-0000-0000-000000000004', 'GPU-MSI-4070S'),
  ('50000000-0000-0000-0000-000000000004', 'SSD-SAM-990-1T'),
  ('50000000-0000-0000-0000-000000000004', 'PSU-MSI-750-GLD'),
  ('50000000-0000-0000-0000-000000000004', 'CASE-NZXT-H5'),
  ('50000000-0000-0000-0000-000000000004', 'COOL-DC-AK400'),

  ('50000000-0000-0000-0000-000000000005', 'CPU-INT-14700K'),
  ('50000000-0000-0000-0000-000000000005', 'MB-MSI-Z790-D5'),
  ('50000000-0000-0000-0000-000000000005', 'RAM-CORS-D5-32X2'),
  ('50000000-0000-0000-0000-000000000005', 'GPU-ASUS-4080S'),
  ('50000000-0000-0000-0000-000000000005', 'SSD-SAM-990-2T'),
  ('50000000-0000-0000-0000-000000000005', 'PSU-CORS-1000-GLD'),
  ('50000000-0000-0000-0000-000000000005', 'CASE-LIAN-O11'),
  ('50000000-0000-0000-0000-000000000005', 'COOL-CORS-360'),

  ('50000000-0000-0000-0000-000000000006', 'CPU-INT-14700K'),
  ('50000000-0000-0000-0000-000000000006', 'MB-ASUS-B760M-D5'),
  ('50000000-0000-0000-0000-000000000006', 'RAM-CORS-D5-32X2'),
  ('50000000-0000-0000-0000-000000000006', 'GPU-GIGA-4060TI'),
  ('50000000-0000-0000-0000-000000000006', 'SSD-SAM-990-1T'),
  ('50000000-0000-0000-0000-000000000006', 'PSU-CORS-850-GLD'),
  ('50000000-0000-0000-0000-000000000006', 'CASE-NZXT-H5'),
  ('50000000-0000-0000-0000-000000000006', 'COOL-NZXT-240'),

  ('50000000-0000-0000-0000-000000000007', 'CPU-AMD-7950X'),
  ('50000000-0000-0000-0000-000000000007', 'MB-ASUS-X670E-D5'),
  ('50000000-0000-0000-0000-000000000007', 'RAM-CORS-D5-48X2'),
  ('50000000-0000-0000-0000-000000000007', 'GPU-SAP-7800XT'),
  ('50000000-0000-0000-0000-000000000007', 'SSD-SAM-990-2T'),
  ('50000000-0000-0000-0000-000000000007', 'PSU-CORS-850-GLD'),
  ('50000000-0000-0000-0000-000000000007', 'CASE-LIAN-O11'),
  ('50000000-0000-0000-0000-000000000007', 'COOL-CORS-360'),

  ('50000000-0000-0000-0000-000000000008', 'CPU-INT-14900K'),
  ('50000000-0000-0000-0000-000000000008', 'MB-MSI-Z790-D5'),
  ('50000000-0000-0000-0000-000000000008', 'RAM-CORS-D5-48X2'),
  ('50000000-0000-0000-0000-000000000008', 'GPU-MSI-4090'),
  ('50000000-0000-0000-0000-000000000008', 'SSD-SAM-990-2T'),
  ('50000000-0000-0000-0000-000000000008', 'PSU-CORS-1000-GLD'),
  ('50000000-0000-0000-0000-000000000008', 'CASE-LIAN-O11'),
  ('50000000-0000-0000-0000-000000000008', 'COOL-CORS-360')
) AS v(combo_id, sku)
JOIN products p ON p.sku = v.sku
ON CONFLICT (combo_id, product_id) DO NOTHING;
