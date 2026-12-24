ALTER TABLE companies
    ADD COLUMN logo_data BYTEA,
    ADD COLUMN logo_content_type VARCHAR(40);
