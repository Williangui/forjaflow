ALTER TABLE webhook_events
    ADD COLUMN processing_at TIMESTAMP WITH TIME ZONE;

CREATE INDEX idx_webhook_events_processing
    ON webhook_events(status, processing_at);
