-- ===== 1. Mở rộng bảng pc_build =====
ALTER TABLE pc_build
    ADD COLUMN IF NOT EXISTS version BIGINT NOT NULL DEFAULT 0,
    ADD COLUMN IF NOT EXISTS created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    ADD COLUMN IF NOT EXISTS updated_at TIMESTAMPTZ NOT NULL DEFAULT now();

CREATE INDEX IF NOT EXISTS ix_pc_build_customer_updated ON pc_build (customer_id, updated_at DESC);

-- ===== 2. Mở rộng bảng build_item =====
ALTER TABLE build_item
    ADD COLUMN IF NOT EXISTS category VARCHAR(30);

CREATE INDEX IF NOT EXISTS ix_build_item_product ON build_item (product_id);

-- ===== 3. Mở rộng bảng compatibility_rule =====
ALTER TABLE compatibility_rule
    ADD COLUMN IF NOT EXISTS rule_code VARCHAR(64) UNIQUE,
    ADD COLUMN IF NOT EXISTS description VARCHAR(500),
    ADD COLUMN IF NOT EXISTS message_template VARCHAR(500),
    ADD COLUMN IF NOT EXISTS suggested_action VARCHAR(500),
    ADD COLUMN IF NOT EXISTS is_mandatory BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS version BIGINT NOT NULL DEFAULT 0,
    ADD COLUMN IF NOT EXISTS updated_at TIMESTAMPTZ NOT NULL DEFAULT now();

-- ===== 4. Seed cấu hình cho 12 rule MVP =====
INSERT INTO compatibility_rule
    (id, rule_code, name, description, severity, parameters, message_template,
     suggested_action, is_active, is_mandatory, version, updated_at)
VALUES
    ('c0a00000-0000-4000-8000-000000000001', 'CPU_MOTHERBOARD_SOCKET',
     'Socket CPU và bo mạch chủ', 'CPU phải sử dụng cùng loại socket với bo mạch chủ.',
     'BLOCKING', '{}'::jsonb, 'Socket {cpuSocket} của CPU không khớp với socket {boardSocket} của bo mạch chủ.',
     'Chọn CPU hoặc bo mạch chủ có cùng loại socket.', TRUE, TRUE, 0, now()),
    ('c0a00000-0000-4000-8000-000000000002', 'MEMORY_TYPE',
     'Loại RAM và bo mạch chủ', 'Tất cả thanh RAM phải cùng loại (DDR4 hoặc DDR5) và phù hợp với bo mạch chủ.',
     'BLOCKING', '{}'::jsonb,
     'RAM {memoryType} không tương thích với bo mạch chủ hỗ trợ RAM {boardMemoryType}.',
     'Chọn RAM đúng loại mà bo mạch chủ hỗ trợ.', TRUE, TRUE, 0, now()),
    ('c0a00000-0000-4000-8000-000000000003', 'CASE_FORM_FACTOR',
     'Kích cỡ bo mạch chủ và vỏ máy', 'Kích cỡ bo mạch chủ không được vượt quá chuẩn lớn nhất mà vỏ máy hỗ trợ.',
     'BLOCKING', '{}'::jsonb,
     'Bo mạch chủ chuẩn {boardFormFactor} vượt quá chuẩn {caseMaxFormFactor} lớn nhất mà vỏ máy hỗ trợ.',
     'Chọn vỏ máy hỗ trợ kích cỡ bo mạch chủ hoặc chọn bo mạch chủ nhỏ hơn.', TRUE, TRUE, 0, now()),
    ('c0a00000-0000-4000-8000-000000000004', 'PSU_WATTAGE',
     'Công suất bộ nguồn', 'Bộ nguồn phải đáp ứng công suất tải liên tục ước tính. Kết quả này không bảo đảm khả năng đáp ứng các đợt tăng công suất đột ngột.',
     'BLOCKING', '{"baseLoadW": 50, "safetyMarginPercent": 15}'::jsonb,
     'Bộ nguồn {wattageW} W thấp hơn mức tối thiểu ước tính {requiredPsuW} W cho tải liên tục.',
     'Chọn bộ nguồn có công suất ít nhất bằng mức ước tính.', TRUE, TRUE, 0, now()),
    ('c0a00000-0000-4000-8000-000000000005', 'MEMORY_CAPACITY',
     'Số khe và dung lượng RAM', 'Tổng số thanh RAM và tổng dung lượng RAM không được vượt quá số khe và dung lượng tối đa mà bo mạch chủ hỗ trợ.',
     'BLOCKING', '{}'::jsonb, '{detail}',
     'Giảm số thanh hoặc dung lượng RAM, hoặc chọn bo mạch chủ hỗ trợ nhiều hơn.', TRUE, FALSE, 0, now()),
    ('c0a00000-0000-4000-8000-000000000006', 'GPU_LENGTH',
     'Chiều dài card đồ họa và vỏ máy', 'Chiều dài card đồ họa không được vượt quá giới hạn mà vỏ máy hỗ trợ.',
     'BLOCKING', '{}'::jsonb, 'Card đồ họa dài {gpuLengthMm} mm, vượt giới hạn {caseMaxGpuLengthMm} mm của vỏ máy.',
     'Chọn card đồ họa ngắn hơn hoặc vỏ máy có khoảng trống lớn hơn.', TRUE, FALSE, 0, now()),
    ('c0a00000-0000-4000-8000-000000000007', 'COOLER_SOCKET',
     'Socket CPU và tản nhiệt', 'Socket của CPU phải nằm trong danh sách socket mà tản nhiệt hỗ trợ.',
     'BLOCKING', '{}'::jsonb,
     'Tản nhiệt không hỗ trợ socket {cpuSocket} của CPU (các socket được hỗ trợ: {coolerSockets}).',
     'Chọn tản nhiệt hỗ trợ socket của CPU.', TRUE, FALSE, 0, now()),
    ('c0a00000-0000-4000-8000-000000000008', 'COOLER_HEIGHT',
     'Chiều cao tản nhiệt và vỏ máy', 'Chiều cao tản nhiệt khí không được vượt quá giới hạn mà vỏ máy hỗ trợ.',
     'BLOCKING', '{}'::jsonb, 'Tản nhiệt cao {coolerHeightMm} mm, vượt giới hạn {caseMaxCoolerHeightMm} mm của vỏ máy.',
     'Chọn tản nhiệt thấp hơn hoặc vỏ máy có khoảng trống lớn hơn.', TRUE, FALSE, 0, now()),
    ('c0a00000-0000-4000-8000-000000000009', 'COOLER_TDP',
     'TDP của CPU và khả năng tản nhiệt', 'TDP của CPU không nên vượt quá mức TDP tối đa của tản nhiệt. Giá trị TDP do nhà sản xuất công bố chỉ mang tính ước tính.',
     'WARNING', '{}'::jsonb,
     'TDP {cpuTdpW} W của CPU vượt mức tối đa {coolerMaxTdpW} W của tản nhiệt; cần kiểm tra lại khả năng tản nhiệt.',
     'Cân nhắc chọn tản nhiệt có khả năng làm mát cao hơn.', TRUE, FALSE, 0, now()),
    ('c0a00000-0000-4000-8000-000000000010', 'STORAGE_INTERFACE',
     'Giao tiếp ổ lưu trữ và khả năng hỗ trợ của bo mạch chủ', 'Số ổ M.2 PCIe/NVMe và ổ SATA 2,5/3,5 inch không được vượt quá số khe M.2 và cổng SATA của bo mạch chủ.',
     'BLOCKING', '{}'::jsonb, '{detail}',
     'Chọn ổ lưu trữ được hỗ trợ hoặc bo mạch chủ có đủ khe M.2 và cổng SATA.', TRUE, FALSE, 0, now()),
    ('c0a00000-0000-4000-8000-000000000011', 'PSU_CASE_FIT',
     'Kích cỡ bộ nguồn và vỏ máy', 'Kích cỡ bộ nguồn phải được vỏ máy hỗ trợ.',
     'BLOCKING', '{}'::jsonb,
     'Bộ nguồn chuẩn {psuFormFactor} không phù hợp với vỏ máy hỗ trợ chuẩn {casePsuFormFactor}.',
     'Chọn bộ nguồn có kích cỡ được vỏ máy hỗ trợ.', TRUE, FALSE, 0, now()),
    ('c0a00000-0000-4000-8000-000000000012', 'GPU_PRESENCE',
     'Xuất hình khi không có card đồ họa rời', 'Cấu hình không có card đồ họa rời cần CPU có đồ họa tích hợp để xuất hình.',
     'SUGGESTION', '{}'::jsonb,
     'Cấu hình chưa có card đồ họa rời và CPU {cpuName} không có đồ họa tích hợp; cần bổ sung card đồ họa để xuất hình.',
     'Bổ sung card đồ họa hoặc chọn CPU có đồ họa tích hợp nếu không cần hiệu năng chơi game.', TRUE, FALSE, 0, now())
ON CONFLICT (rule_code) DO NOTHING;

-- Test-case storage thuộc Phase 6 và được thêm cùng tính năng quản trị rule.
