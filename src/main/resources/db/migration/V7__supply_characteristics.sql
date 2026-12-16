CREATE TABLE supply_characteristic_categories (
    id UUID PRIMARY KEY,
    name VARCHAR(80) NOT NULL UNIQUE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE supply_characteristic_values (
    id UUID PRIMARY KEY,
    category_id UUID NOT NULL REFERENCES supply_characteristic_categories(id),
    characteristic_value VARCHAR(80) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_supply_characteristic_value UNIQUE (category_id, characteristic_value)
);

ALTER TABLE secondary_supplies
    ADD COLUMN characteristic_value_id UUID REFERENCES supply_characteristic_values(id);


