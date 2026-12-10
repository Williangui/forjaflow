CREATE TABLE products (
    id UUID PRIMARY KEY,
    sku VARCHAR(80) NOT NULL UNIQUE,
    name VARCHAR(200) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE product_variations (
    id UUID PRIMARY KEY,
    product_id UUID NOT NULL REFERENCES products(id),
    name VARCHAR(200) NOT NULL,
    sku VARCHAR(80) NOT NULL UNIQUE,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE filament_spools (
    id UUID PRIMARY KEY,
    code VARCHAR(80) NOT NULL UNIQUE,
    brand VARCHAR(120),
    material VARCHAR(20) NOT NULL,
    color VARCHAR(80),
    initial_grams NUMERIC(12, 3) NOT NULL CHECK (initial_grams > 0),
    remaining_grams NUMERIC(12, 3) NOT NULL CHECK (remaining_grams >= 0),
    minimum_alert_grams NUMERIC(12, 3) NOT NULL CHECK (minimum_alert_grams >= 0),
    purchase_cost NUMERIC(14, 2) NOT NULL CHECK (purchase_cost >= 0),
    currency VARCHAR(3) NOT NULL DEFAULT 'BRL',
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT remaining_not_greater_than_initial
        CHECK (remaining_grams <= initial_grams)
);

CREATE TABLE stock_movements (
    id UUID PRIMARY KEY,
    spool_id UUID NOT NULL REFERENCES filament_spools(id),
    movement_type VARCHAR(20) NOT NULL,
    grams NUMERIC(12, 3) NOT NULL CHECK (grams > 0),
    direction VARCHAR(3),
    reference_type VARCHAR(80),
    reference_id UUID,
    note VARCHAR(500),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT valid_movement_direction CHECK (
        (movement_type = 'ADJUSTMENT' AND direction IS NOT NULL AND direction IN ('IN', 'OUT'))
        OR (movement_type <> 'ADJUSTMENT' AND direction IS NULL)
    )
);

CREATE INDEX idx_product_variations_product_id
    ON product_variations(product_id);

CREATE INDEX idx_stock_movements_spool_id
    ON stock_movements(spool_id);
