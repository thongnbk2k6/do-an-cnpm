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
     'CPU and motherboard socket', 'CPU must have the same socket as the motherboard.',
     'BLOCKING', '{}'::jsonb, 'CPU socket {cpuSocket} does not match the motherboard socket {boardSocket}.',
     'Choose a CPU or motherboard with the same socket.', TRUE, TRUE, 0, now()),
    ('c0a00000-0000-4000-8000-000000000002', 'MEMORY_TYPE',
     'Memory type and motherboard', 'All memory modules must be the same type (DDR4 or DDR5) as the motherboard.',
     'BLOCKING', '{}'::jsonb,
     'Memory type {memoryType} is incompatible with the motherboard, which supports {boardMemoryType}.',
     'Choose memory that matches the motherboard type.', TRUE, TRUE, 0, now()),
    ('c0a00000-0000-4000-8000-000000000003', 'CASE_FORM_FACTOR',
     'Motherboard and case form factor', 'The motherboard must not exceed the maximum form factor supported by the case.',
     'BLOCKING', '{}'::jsonb,
     'Motherboard {boardFormFactor} exceeds the maximum form factor {caseMaxFormFactor} supported by the case.',
     'Choose a case that supports the motherboard form factor.', TRUE, TRUE, 0, now()),
    ('c0a00000-0000-4000-8000-000000000004', 'PSU_WATTAGE',
     'PSU wattage', 'The PSU must meet the estimated continuous load. This does not certify its ability to handle transient loads.',
     'BLOCKING', '{"baseLoadW": 50, "safetyMarginPercent": 15}'::jsonb,
     'The {wattageW}W PSU is below the estimated minimum of {requiredPsuW}W for continuous load.',
     'Choose a PSU with wattage at least as high as the estimate.', TRUE, TRUE, 0, now()),
    ('c0a00000-0000-4000-8000-000000000005', 'MEMORY_CAPACITY',
     'RAM slots and capacity', 'The total number of RAM modules and total capacity must not exceed the motherboard''s slot count and maximum supported capacity.',
     'BLOCKING', '{}'::jsonb, '{detail}',
     'Reduce the memory module count or capacity.', TRUE, FALSE, 0, now()),
    ('c0a00000-0000-4000-8000-000000000006', 'GPU_LENGTH',
     'GPU and case length', 'The graphics card must not exceed the maximum GPU length supported by the case.',
     'BLOCKING', '{}'::jsonb, 'GPU length {gpuLengthMm} mm exceeds the case limit of {caseMaxGpuLengthMm} mm.',
     'Choose a shorter GPU or a case with more clearance.', TRUE, FALSE, 0, now()),
    ('c0a00000-0000-4000-8000-000000000007', 'COOLER_SOCKET',
     'CPU and cooler socket support', 'The CPU socket must be included in the cooler''s supported socket list.',
     'BLOCKING', '{}'::jsonb,
     'The cooler does not support CPU socket {cpuSocket} (supported sockets: {coolerSockets}).',
     'Choose a cooler that supports the CPU socket.', TRUE, FALSE, 0, now()),
    ('c0a00000-0000-4000-8000-000000000008', 'COOLER_HEIGHT',
     'Cooler and case height', 'An air cooler must not exceed the maximum cooler height supported by the case.',
     'BLOCKING', '{}'::jsonb, 'Cooler height {coolerHeightMm} mm exceeds the case limit of {caseMaxCoolerHeightMm} mm.',
     'Choose a shorter cooler or a case with more clearance.', TRUE, FALSE, 0, now()),
    ('c0a00000-0000-4000-8000-000000000009', 'COOLER_TDP',
     'CPU TDP and cooler capacity', 'CPU TDP should not exceed the cooler''s rated maximum TDP. Manufacturer TDP values are estimates.',
     'WARNING', '{}'::jsonb,
     'CPU TDP of {cpuTdpW} W exceeds the cooler''s rated maximum of {coolerMaxTdpW} W; verify cooling capacity.',
     'Consider a cooler with a higher rated capacity.', TRUE, FALSE, 0, now()),
    ('c0a00000-0000-4000-8000-000000000010', 'STORAGE_INTERFACE',
     'Storage interfaces and motherboard capacity', 'M.2 PCIe/NVMe and 2.5/3.5-inch SATA drives must fit the motherboard''s M.2 slot and SATA port counts.',
     'BLOCKING', '{}'::jsonb, '{detail}',
     'Choose supported drives or a motherboard with enough ports and slots.', TRUE, FALSE, 0, now()),
    ('c0a00000-0000-4000-8000-000000000011', 'PSU_CASE_FIT',
     'PSU and case form factor', 'The PSU form factor must be supported by the case.',
     'BLOCKING', '{}'::jsonb,
     'The {psuFormFactor} PSU is not supported by the case, which supports {casePsuFormFactor}.',
     'Choose a PSU form factor supported by the case.', TRUE, FALSE, 0, now()),
    ('c0a00000-0000-4000-8000-000000000012', 'GPU_PRESENCE',
     'Display output without a dedicated GPU', 'A build without a dedicated graphics card needs a CPU with integrated graphics to provide display output.',
     'SUGGESTION', '{}'::jsonb,
     'The build has no dedicated graphics card and {cpuName} has no integrated graphics; a GPU is needed for display output.',
     'Add a GPU or choose a CPU with integrated graphics.', TRUE, FALSE, 0, now())
ON CONFLICT (rule_code) DO NOTHING;

-- Test-case storage thuộc Phase 6 và được thêm cùng tính năng quản trị rule.
