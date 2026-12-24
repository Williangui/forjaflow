CREATE TABLE quote_number_sequences (
    id UUID PRIMARY KEY,
    company_id UUID NOT NULL UNIQUE REFERENCES companies(id) ON DELETE CASCADE,
    next_value BIGINT NOT NULL DEFAULT 0 CHECK (next_value >= 0)
);

INSERT INTO quote_number_sequences (id, company_id, next_value)
SELECT id, id, 0 FROM companies;

CREATE TABLE quotes (
    id UUID PRIMARY KEY,
    company_id UUID NOT NULL REFERENCES companies(id),
    quote_number VARCHAR(20) NOT NULL,
    status VARCHAR(20) NOT NULL CHECK (status IN ('PENDING', 'CONVERTED')),
    customer_name VARCHAR(200) NOT NULL,
    customer_phone VARCHAR(40),
    delivery_deadline DATE NOT NULL,
    valid_until DATE NOT NULL,
    company_name VARCHAR(160) NOT NULL,
    logo_asset_id UUID REFERENCES file_assets(id),
    company_email VARCHAR(200),
    company_whatsapp VARCHAR(40),
    company_instagram VARCHAR(120),
    payment_conditions VARCHAR(2000),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_quotes_company_number UNIQUE (company_id, quote_number)
);

CREATE TABLE quote_items (
    id UUID PRIMARY KEY,
    company_id UUID NOT NULL REFERENCES companies(id),
    quote_id UUID NOT NULL REFERENCES quotes(id) ON DELETE CASCADE,
    description VARCHAR(200) NOT NULL,
    quantity INTEGER NOT NULL CHECK (quantity > 0),
    unit_price NUMERIC(14, 2) NOT NULL CHECK (unit_price >= 0),
    variation_id UUID REFERENCES product_variations(id),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_quotes_company_created ON quotes(company_id, created_at DESC);
