CREATE TABLE pricing_settings (
    id BIGINT PRIMARY KEY CHECK (id = 1),
    packaging_cost NUMERIC(14, 2) NOT NULL CHECK (packaging_cost >= 0),
    other_cost NUMERIC(14, 2) NOT NULL CHECK (other_cost >= 0),
    electricity_rate_per_kwh NUMERIC(14, 4) NOT NULL CHECK (electricity_rate_per_kwh >= 0),
    machine_cost_per_hour NUMERIC(14, 2) NOT NULL CHECK (machine_cost_per_hour >= 0),
    commission_percent NUMERIC(7, 4) NOT NULL CHECK (commission_percent BETWEEN 0 AND 100),
    fixed_marketplace_fee NUMERIC(14, 2) NOT NULL CHECK (fixed_marketplace_fee >= 0),
    target_margin_percent NUMERIC(7, 4) NOT NULL CHECK (target_margin_percent BETWEEN 0 AND 99.99)
);

INSERT INTO pricing_settings (
    id, packaging_cost, other_cost, electricity_rate_per_kwh, machine_cost_per_hour,
    commission_percent, fixed_marketplace_fee, target_margin_percent
) VALUES (1, 5, 0, 0, 0, 10, 2, 20);
