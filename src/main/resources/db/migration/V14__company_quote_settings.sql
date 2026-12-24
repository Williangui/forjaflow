ALTER TABLE companies
    ADD COLUMN logo_asset_id UUID REFERENCES file_assets(id),
    ADD COLUMN email VARCHAR(200),
    ADD COLUMN whatsapp VARCHAR(40),
    ADD COLUMN instagram VARCHAR(120),
    ADD COLUMN payment_conditions VARCHAR(2000),
    ADD COLUMN default_delivery_days INTEGER NOT NULL DEFAULT 7 CHECK (default_delivery_days BETWEEN 1 AND 365),
    ADD COLUMN quote_validity_days INTEGER NOT NULL DEFAULT 7 CHECK (quote_validity_days BETWEEN 1 AND 365);
