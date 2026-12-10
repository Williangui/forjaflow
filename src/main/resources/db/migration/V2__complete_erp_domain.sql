ALTER TABLE product_variations ADD COLUMN slicing_file_key VARCHAR(500);
ALTER TABLE product_variations ADD COLUMN slicing_filament_grams NUMERIC(12, 3);
ALTER TABLE product_variations ADD COLUMN estimated_print_minutes INTEGER;
ALTER TABLE product_variations ADD COLUMN packaging_cost NUMERIC(14, 2) NOT NULL DEFAULT 0;

CREATE TABLE variation_filaments (
    id UUID PRIMARY KEY,
    variation_id UUID NOT NULL REFERENCES product_variations(id) ON DELETE CASCADE,
    slot_number SMALLINT NOT NULL CHECK (slot_number BETWEEN 1 AND 4),
    material VARCHAR(20) NOT NULL,
    color VARCHAR(80),
    grams NUMERIC(12, 3) NOT NULL CHECK (grams > 0),
    CONSTRAINT uk_variation_filament_slot UNIQUE (variation_id, slot_number)
);

CREATE TABLE marketplace_channels (
    id UUID PRIMARY KEY,
    name VARCHAR(40) NOT NULL UNIQUE,
    display_name VARCHAR(120) NOT NULL,
    commission_percent NUMERIC(7, 4) NOT NULL DEFAULT 0 CHECK (commission_percent BETWEEN 0 AND 100),
    fixed_fee NUMERIC(14, 2) NOT NULL DEFAULT 0 CHECK (fixed_fee >= 0),
    free_shipping_percent NUMERIC(7, 4) NOT NULL DEFAULT 0 CHECK (free_shipping_percent BETWEEN 0 AND 100),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE marketplace_credentials (
    id UUID PRIMARY KEY,
    channel_id UUID NOT NULL UNIQUE REFERENCES marketplace_channels(id),
    account_name VARCHAR(160) NOT NULL,
    client_id VARCHAR(300),
    client_secret_ciphertext TEXT,
    access_token_ciphertext TEXT,
    refresh_token_ciphertext TEXT,
    token_expires_at TIMESTAMP WITH TIME ZONE,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE marketplace_orders (
    id UUID PRIMARY KEY,
    channel_id UUID REFERENCES marketplace_channels(id),
    external_order_id VARCHAR(160),
    source VARCHAR(20) NOT NULL CHECK (source IN ('MANUAL', 'MERCADO_LIVRE', 'SHOPEE', 'CSV')),
    status VARCHAR(24) NOT NULL CHECK (status IN ('RECEIVED', 'APPROVED', 'IN_PRODUCTION', 'READY_TO_SHIP', 'SHIPPED', 'CANCELLED', 'REFUNDED')),
    customer_name VARCHAR(200),
    customer_reference VARCHAR(200),
    gross_amount NUMERIC(14, 2) NOT NULL CHECK (gross_amount >= 0),
    marketplace_fee NUMERIC(14, 2) NOT NULL DEFAULT 0 CHECK (marketplace_fee >= 0),
    shipping_fee NUMERIC(14, 2) NOT NULL DEFAULT 0 CHECK (shipping_fee >= 0),
    net_amount NUMERIC(14, 2) NOT NULL CHECK (net_amount >= 0),
    shipping_deadline TIMESTAMP WITH TIME ZONE,
    shipping_label_key VARCHAR(500),
    notes VARCHAR(1000),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE UNIQUE INDEX uk_marketplace_external_order
    ON marketplace_orders(channel_id, external_order_id);

CREATE TABLE marketplace_order_items (
    id UUID PRIMARY KEY,
    order_id UUID NOT NULL REFERENCES marketplace_orders(id) ON DELETE CASCADE,
    variation_id UUID NOT NULL REFERENCES product_variations(id),
    quantity INTEGER NOT NULL CHECK (quantity > 0),
    unit_price NUMERIC(14, 2) NOT NULL CHECK (unit_price >= 0),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE printers (
    id UUID PRIMARY KEY,
    name VARCHAR(120) NOT NULL UNIQUE,
    model VARCHAR(120),
    serial_number VARCHAR(160),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    accumulated_print_minutes BIGINT NOT NULL DEFAULT 0 CHECK (accumulated_print_minutes >= 0),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE printer_ams_slots (
    id UUID PRIMARY KEY,
    printer_id UUID NOT NULL REFERENCES printers(id) ON DELETE CASCADE,
    slot_number SMALLINT NOT NULL CHECK (slot_number BETWEEN 1 AND 4),
    material VARCHAR(20),
    color VARCHAR(80),
    spool_id UUID REFERENCES filament_spools(id),
    CONSTRAINT uk_printer_ams_slot UNIQUE (printer_id, slot_number)
);

CREATE TABLE production_orders (
    id UUID PRIMARY KEY,
    order_number VARCHAR(40) NOT NULL UNIQUE,
    order_item_id UUID UNIQUE REFERENCES marketplace_order_items(id),
    variation_id UUID NOT NULL REFERENCES product_variations(id),
    printer_id UUID REFERENCES printers(id),
    quantity INTEGER NOT NULL CHECK (quantity > 0),
    status VARCHAR(24) NOT NULL CHECK (status IN ('AWAITING_SLICING', 'QUEUED', 'PRINTING', 'POST_PROCESSING', 'PACKING', 'READY_FOR_PICKUP', 'SHIPPED', 'CANCELLED')),
    due_at TIMESTAMP WITH TIME ZONE,
    planned_print_minutes INTEGER CHECK (planned_print_minutes IS NULL OR planned_print_minutes > 0),
    actual_print_minutes INTEGER CHECK (actual_print_minutes IS NULL OR actual_print_minutes >= 0),
    notes VARCHAR(1000),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE production_order_events (
    id UUID PRIMARY KEY,
    production_order_id UUID NOT NULL REFERENCES production_orders(id) ON DELETE CASCADE,
    previous_status VARCHAR(24),
    new_status VARCHAR(24) NOT NULL,
    note VARCHAR(500),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE finished_goods_stock (
    id UUID PRIMARY KEY,
    variation_id UUID NOT NULL UNIQUE REFERENCES product_variations(id),
    quantity INTEGER NOT NULL DEFAULT 0 CHECK (quantity >= 0),
    minimum_quantity INTEGER NOT NULL DEFAULT 0 CHECK (minimum_quantity >= 0),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE finished_goods_movements (
    id UUID PRIMARY KEY,
    variation_id UUID NOT NULL REFERENCES product_variations(id),
    movement_type VARCHAR(20) NOT NULL CHECK (movement_type IN ('PRODUCTION', 'SALE', 'RETURN', 'ADJUSTMENT')),
    direction VARCHAR(3) NOT NULL CHECK (direction IN ('IN', 'OUT')),
    quantity INTEGER NOT NULL CHECK (quantity > 0),
    reference_type VARCHAR(80),
    reference_id UUID,
    note VARCHAR(500),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE secondary_supplies (
    id UUID PRIMARY KEY,
    sku VARCHAR(80) NOT NULL UNIQUE,
    name VARCHAR(160) NOT NULL,
    unit VARCHAR(24) NOT NULL,
    quantity NUMERIC(12, 3) NOT NULL DEFAULT 0 CHECK (quantity >= 0),
    minimum_quantity NUMERIC(12, 3) NOT NULL DEFAULT 0 CHECK (minimum_quantity >= 0),
    unit_cost NUMERIC(14, 4) NOT NULL DEFAULT 0 CHECK (unit_cost >= 0),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE secondary_supply_movements (
    id UUID PRIMARY KEY,
    supply_id UUID NOT NULL REFERENCES secondary_supplies(id),
    movement_type VARCHAR(20) NOT NULL CHECK (movement_type IN ('PURCHASE', 'CONSUMPTION', 'LOSS', 'ADJUSTMENT', 'RETURN')),
    direction VARCHAR(3) NOT NULL CHECK (direction IN ('IN', 'OUT')),
    quantity NUMERIC(12, 3) NOT NULL CHECK (quantity > 0),
    reference_type VARCHAR(80),
    reference_id UUID,
    note VARCHAR(500),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE production_scrap (
    id UUID PRIMARY KEY,
    production_order_id UUID REFERENCES production_orders(id),
    spool_id UUID REFERENCES filament_spools(id),
    grams NUMERIC(12, 3) NOT NULL CHECK (grams > 0),
    reason VARCHAR(500) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE maintenance_tasks (
    id UUID PRIMARY KEY,
    printer_id UUID NOT NULL REFERENCES printers(id),
    title VARCHAR(160) NOT NULL,
    description VARCHAR(500),
    interval_print_minutes BIGINT CHECK (interval_print_minutes IS NULL OR interval_print_minutes > 0),
    due_at TIMESTAMP WITH TIME ZONE,
    status VARCHAR(20) NOT NULL CHECK (status IN ('PENDING', 'COMPLETED', 'CANCELLED')),
    completed_at TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE printer_hour_logs (
    id UUID PRIMARY KEY,
    printer_id UUID NOT NULL REFERENCES printers(id),
    production_order_id UUID REFERENCES production_orders(id),
    print_minutes INTEGER NOT NULL CHECK (print_minutes > 0),
    note VARCHAR(500),
    recorded_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE finance_entries (
    id UUID PRIMARY KEY,
    entry_type VARCHAR(16) NOT NULL CHECK (entry_type IN ('INCOME', 'EXPENSE')),
    category VARCHAR(32) NOT NULL CHECK (category IN ('SALE', 'FILAMENT', 'PACKAGING', 'ENERGY', 'MAINTENANCE', 'TAX', 'FEE', 'REFUND', 'OTHER')),
    description VARCHAR(240) NOT NULL,
    amount NUMERIC(14, 2) NOT NULL CHECK (amount >= 0),
    currency VARCHAR(3) NOT NULL DEFAULT 'BRL',
    order_id UUID REFERENCES marketplace_orders(id),
    occurred_at TIMESTAMP WITH TIME ZONE NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE marketplace_settlements (
    id UUID PRIMARY KEY,
    channel_id UUID NOT NULL REFERENCES marketplace_channels(id),
    external_settlement_id VARCHAR(160) NOT NULL,
    gross_amount NUMERIC(14, 2) NOT NULL CHECK (gross_amount >= 0),
    fees_amount NUMERIC(14, 2) NOT NULL CHECK (fees_amount >= 0),
    shipping_amount NUMERIC(14, 2) NOT NULL CHECK (shipping_amount >= 0),
    refunds_amount NUMERIC(14, 2) NOT NULL DEFAULT 0 CHECK (refunds_amount >= 0),
    net_amount NUMERIC(14, 2) NOT NULL,
    paid_at TIMESTAMP WITH TIME ZONE,
    reconciled BOOLEAN NOT NULL DEFAULT FALSE,
    notes VARCHAR(500),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_marketplace_settlement UNIQUE (channel_id, external_settlement_id)
);

CREATE TABLE marketplace_settlement_orders (
    settlement_id UUID NOT NULL REFERENCES marketplace_settlements(id) ON DELETE CASCADE,
    order_id UUID NOT NULL REFERENCES marketplace_orders(id),
    PRIMARY KEY (settlement_id, order_id)
);

CREATE TABLE webhook_events (
    id UUID PRIMARY KEY,
    channel_id UUID NOT NULL REFERENCES marketplace_channels(id),
    external_event_id VARCHAR(200) NOT NULL,
    event_type VARCHAR(120) NOT NULL,
    payload TEXT NOT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'RECEIVED' CHECK (status IN ('RECEIVED', 'PROCESSING', 'PROCESSED', 'FAILED')),
    attempts INTEGER NOT NULL DEFAULT 0 CHECK (attempts >= 0),
    received_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    processed_at TIMESTAMP WITH TIME ZONE,
    last_error VARCHAR(1000),
    CONSTRAINT uk_webhook_event UNIQUE (channel_id, external_event_id)
);

CREATE TABLE file_assets (
    id UUID PRIMARY KEY,
    storage_key VARCHAR(500) NOT NULL UNIQUE,
    original_name VARCHAR(255) NOT NULL,
    content_type VARCHAR(160) NOT NULL,
    size_bytes BIGINT NOT NULL CHECK (size_bytes >= 0),
    checksum_sha256 VARCHAR(64),
    asset_type VARCHAR(24) NOT NULL CHECK (asset_type IN ('SLICING_PROJECT', 'SHIPPING_LABEL', 'OTHER')),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_orders_status_deadline ON marketplace_orders(status, shipping_deadline);
CREATE INDEX idx_production_queue ON production_orders(status, due_at);
CREATE INDEX idx_finished_goods_low_stock ON finished_goods_stock(quantity, minimum_quantity);
CREATE INDEX idx_secondary_supplies_low_stock ON secondary_supplies(quantity, minimum_quantity);
CREATE INDEX idx_maintenance_due ON maintenance_tasks(printer_id, status, due_at);
CREATE INDEX idx_finance_entries_date ON finance_entries(occurred_at, entry_type);
CREATE INDEX idx_webhook_events_queue ON webhook_events(status, received_at);
