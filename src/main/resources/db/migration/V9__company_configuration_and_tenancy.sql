CREATE TABLE companies (
    id UUID PRIMARY KEY,
    name VARCHAR(160) NOT NULL,
    segment VARCHAR(32) NOT NULL CHECK (segment IN ('IMPRESSAO_3D', 'PERSONALIZADOS')),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

INSERT INTO companies (id, name, segment)
VALUES ('00000000-0000-0000-0000-000000000001', 'Empresa padrão', 'IMPRESSAO_3D');

ALTER TABLE products ADD COLUMN company_id UUID NOT NULL DEFAULT '00000000-0000-0000-0000-000000000001' REFERENCES companies(id);
ALTER TABLE product_variations ADD COLUMN company_id UUID NOT NULL DEFAULT '00000000-0000-0000-0000-000000000001' REFERENCES companies(id);
ALTER TABLE variation_filaments ADD COLUMN company_id UUID NOT NULL DEFAULT '00000000-0000-0000-0000-000000000001' REFERENCES companies(id);
ALTER TABLE filament_spools ADD COLUMN company_id UUID NOT NULL DEFAULT '00000000-0000-0000-0000-000000000001' REFERENCES companies(id);
ALTER TABLE stock_movements ADD COLUMN company_id UUID NOT NULL DEFAULT '00000000-0000-0000-0000-000000000001' REFERENCES companies(id);
ALTER TABLE marketplace_channels ADD COLUMN company_id UUID NOT NULL DEFAULT '00000000-0000-0000-0000-000000000001' REFERENCES companies(id);
ALTER TABLE marketplace_credentials ADD COLUMN company_id UUID NOT NULL DEFAULT '00000000-0000-0000-0000-000000000001' REFERENCES companies(id);
ALTER TABLE marketplace_orders ADD COLUMN company_id UUID NOT NULL DEFAULT '00000000-0000-0000-0000-000000000001' REFERENCES companies(id);
ALTER TABLE marketplace_order_items ADD COLUMN company_id UUID NOT NULL DEFAULT '00000000-0000-0000-0000-000000000001' REFERENCES companies(id);
ALTER TABLE printers ADD COLUMN company_id UUID NOT NULL DEFAULT '00000000-0000-0000-0000-000000000001' REFERENCES companies(id);
ALTER TABLE printer_ams_slots ADD COLUMN company_id UUID NOT NULL DEFAULT '00000000-0000-0000-0000-000000000001' REFERENCES companies(id);
ALTER TABLE production_orders ADD COLUMN company_id UUID NOT NULL DEFAULT '00000000-0000-0000-0000-000000000001' REFERENCES companies(id);
ALTER TABLE production_order_events ADD COLUMN company_id UUID NOT NULL DEFAULT '00000000-0000-0000-0000-000000000001' REFERENCES companies(id);
ALTER TABLE finished_goods_stock ADD COLUMN company_id UUID NOT NULL DEFAULT '00000000-0000-0000-0000-000000000001' REFERENCES companies(id);
ALTER TABLE finished_goods_movements ADD COLUMN company_id UUID NOT NULL DEFAULT '00000000-0000-0000-0000-000000000001' REFERENCES companies(id);
ALTER TABLE secondary_supplies ADD COLUMN company_id UUID NOT NULL DEFAULT '00000000-0000-0000-0000-000000000001' REFERENCES companies(id);
ALTER TABLE secondary_supply_movements ADD COLUMN company_id UUID NOT NULL DEFAULT '00000000-0000-0000-0000-000000000001' REFERENCES companies(id);
ALTER TABLE production_scrap ADD COLUMN company_id UUID NOT NULL DEFAULT '00000000-0000-0000-0000-000000000001' REFERENCES companies(id);
ALTER TABLE maintenance_tasks ADD COLUMN company_id UUID NOT NULL DEFAULT '00000000-0000-0000-0000-000000000001' REFERENCES companies(id);
ALTER TABLE printer_hour_logs ADD COLUMN company_id UUID NOT NULL DEFAULT '00000000-0000-0000-0000-000000000001' REFERENCES companies(id);
ALTER TABLE finance_entries ADD COLUMN company_id UUID NOT NULL DEFAULT '00000000-0000-0000-0000-000000000001' REFERENCES companies(id);
ALTER TABLE marketplace_settlements ADD COLUMN company_id UUID NOT NULL DEFAULT '00000000-0000-0000-0000-000000000001' REFERENCES companies(id);
ALTER TABLE supply_characteristic_categories ADD COLUMN company_id UUID NOT NULL DEFAULT '00000000-0000-0000-0000-000000000001' REFERENCES companies(id);
ALTER TABLE supply_characteristic_values ADD COLUMN company_id UUID NOT NULL DEFAULT '00000000-0000-0000-0000-000000000001' REFERENCES companies(id);
ALTER TABLE webhook_events ADD COLUMN company_id UUID NOT NULL DEFAULT '00000000-0000-0000-0000-000000000001' REFERENCES companies(id);
ALTER TABLE file_assets ADD COLUMN company_id UUID NOT NULL DEFAULT '00000000-0000-0000-0000-000000000001' REFERENCES companies(id);

CREATE TABLE application_user_companies (
    user_id UUID NOT NULL REFERENCES application_users(id) ON DELETE CASCADE,
    company_id UUID NOT NULL REFERENCES companies(id) ON DELETE CASCADE,
    PRIMARY KEY (user_id, company_id)
);

INSERT INTO application_user_companies (user_id, company_id)
SELECT id, '00000000-0000-0000-0000-000000000001'
FROM application_users;

CREATE INDEX idx_user_companies_company ON application_user_companies(company_id, user_id);
CREATE INDEX idx_products_company ON products(company_id);
CREATE INDEX idx_product_variations_company ON product_variations(company_id);
CREATE INDEX idx_filament_spools_company ON filament_spools(company_id);
CREATE INDEX idx_marketplace_orders_company ON marketplace_orders(company_id);
CREATE INDEX idx_production_orders_company ON production_orders(company_id);
CREATE INDEX idx_printers_company ON printers(company_id);
CREATE INDEX idx_finished_goods_stock_company ON finished_goods_stock(company_id);
CREATE INDEX idx_secondary_supplies_company ON secondary_supplies(company_id);
CREATE INDEX idx_finance_entries_company ON finance_entries(company_id);
