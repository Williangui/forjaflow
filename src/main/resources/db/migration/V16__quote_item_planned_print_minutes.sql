ALTER TABLE quote_items
    ADD COLUMN planned_print_minutes INTEGER CHECK (planned_print_minutes IS NULL OR planned_print_minutes > 0);

ALTER TABLE marketplace_order_items
    ADD COLUMN planned_print_minutes INTEGER CHECK (planned_print_minutes IS NULL OR planned_print_minutes > 0);

ALTER TABLE quotes
    ADD COLUMN delivery_days INTEGER NOT NULL DEFAULT 7 CHECK (delivery_days BETWEEN 1 AND 365);

UPDATE quotes
SET delivery_days = GREATEST(1, LEAST(365, delivery_deadline - created_at::date));
