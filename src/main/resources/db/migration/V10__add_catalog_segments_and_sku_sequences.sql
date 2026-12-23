ALTER TABLE products
    ADD COLUMN segment VARCHAR(24) NOT NULL DEFAULT 'IMPRESSAO_3D'
    CHECK (segment IN ('IMPRESSAO_3D', 'PERSONALIZADOS'));

ALTER TABLE products DROP CONSTRAINT IF EXISTS products_sku_key;
ALTER TABLE products DROP CONSTRAINT IF EXISTS uk_products_sku;
ALTER TABLE product_variations DROP CONSTRAINT IF EXISTS product_variations_sku_key;
ALTER TABLE product_variations DROP CONSTRAINT IF EXISTS uk_product_variations_sku;

ALTER TABLE products
    ADD CONSTRAINT uk_products_company_sku UNIQUE (company_id, sku);
ALTER TABLE product_variations
    ADD CONSTRAINT uk_product_variations_company_sku UNIQUE (company_id, sku);

CREATE TABLE catalog_sku_sequences (
    id UUID PRIMARY KEY,
    company_id UUID NOT NULL REFERENCES companies(id) ON DELETE CASCADE,
    segment VARCHAR(24) NOT NULL CHECK (segment IN ('IMPRESSAO_3D', 'PERSONALIZADOS')),
    next_value BIGINT NOT NULL DEFAULT 0 CHECK (next_value >= 0),
    CONSTRAINT uk_catalog_sku_sequence_company_segment UNIQUE (company_id, segment)
);

INSERT INTO catalog_sku_sequences (id, company_id, segment, next_value)
SELECT '00000000-0000-0000-0000-000000000011'::UUID, id, 'IMPRESSAO_3D', 0 FROM companies
UNION ALL
SELECT '00000000-0000-0000-0000-000000000012'::UUID, id, 'PERSONALIZADOS', 0 FROM companies;
