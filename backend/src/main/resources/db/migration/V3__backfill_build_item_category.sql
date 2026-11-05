-- V2 introduced build_item.category as nullable for compatibility with existing rows.
-- Populate it from Catalog's category names before the Builder repository relies on the field.
UPDATE build_item bi
SET category = CASE upper(trim(c.name))
    WHEN 'MAINBOARD' THEN 'MOTHERBOARD'
    WHEN 'RAM' THEN 'MEMORY'
    WHEN 'VGA' THEN 'GPU'
    WHEN 'GRAPHICS CARD' THEN 'GPU'
    WHEN 'VIDEO CARD' THEN 'GPU'
    WHEN 'SSD' THEN 'STORAGE'
    WHEN 'HDD' THEN 'STORAGE'
    WHEN 'POWER SUPPLY' THEN 'PSU'
    WHEN 'PC CASE' THEN 'CASE'
    WHEN 'COMPUTER CASE' THEN 'CASE'
    WHEN 'CPU COOLER' THEN 'COOLER'
    ELSE upper(trim(c.name))
END
FROM product p
JOIN category c ON c.id = p.category_id
WHERE bi.product_id = p.id
  AND bi.category IS NULL;

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM build_item WHERE category IS NULL) THEN
        RAISE EXCEPTION 'Cannot backfill build_item.category for one or more existing products';
    END IF;
    IF EXISTS (
        SELECT 1 FROM build_item
        WHERE category NOT IN ('CPU', 'MOTHERBOARD', 'MEMORY', 'GPU', 'STORAGE', 'PSU', 'CASE', 'COOLER', 'ACCESSORY')
    ) THEN
        RAISE EXCEPTION 'Existing build items use categories unsupported by the Builder domain';
    END IF;
END
$$;

ALTER TABLE build_item ALTER COLUMN category SET NOT NULL;
