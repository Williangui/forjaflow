CREATE TABLE personalized_pricing (
    id UUID PRIMARY KEY,
    company_id UUID NOT NULL REFERENCES companies(id),
    product_id UUID NOT NULL UNIQUE REFERENCES products(id),
    packaging_cost NUMERIC(14, 2) NOT NULL CHECK (packaging_cost >= 0),
    other_cost NUMERIC(14, 2) NOT NULL CHECK (other_cost >= 0),
    commission_percent NUMERIC(7, 4) NOT NULL CHECK (commission_percent BETWEEN 0 AND 100),
    fixed_marketplace_fee NUMERIC(14, 2) NOT NULL CHECK (fixed_marketplace_fee >= 0),
    target_margin_percent NUMERIC(7, 4) NOT NULL CHECK (target_margin_percent BETWEEN 0 AND 99.99),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE personalized_pricing_supplies (
    pricing_id UUID NOT NULL REFERENCES personalized_pricing(id) ON DELETE CASCADE,
    line_number INTEGER NOT NULL CHECK (line_number >= 0),
    supply_name VARCHAR(120) NOT NULL,
    quantity NUMERIC(12, 3) NOT NULL CHECK (quantity > 0),
    unit_cost NUMERIC(14, 4) NOT NULL CHECK (unit_cost >= 0),
    PRIMARY KEY (pricing_id, line_number)
);
