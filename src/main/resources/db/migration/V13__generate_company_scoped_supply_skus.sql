ALTER TABLE secondary_supplies DROP CONSTRAINT IF EXISTS secondary_supplies_sku_key;
ALTER TABLE secondary_supplies DROP CONSTRAINT IF EXISTS uk_secondary_supplies_sku;
ALTER TABLE secondary_supplies
    ADD CONSTRAINT uk_secondary_supplies_company_sku UNIQUE (company_id, sku);

CREATE TABLE supply_sku_sequences (
    id UUID PRIMARY KEY,
    company_id UUID NOT NULL UNIQUE REFERENCES companies(id) ON DELETE CASCADE,
    next_value BIGINT NOT NULL DEFAULT 0 CHECK (next_value >= 0)
);

INSERT INTO supply_sku_sequences (id, company_id, next_value)
SELECT id, id, 0
FROM companies;
