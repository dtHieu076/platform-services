CREATE TABLE domain_event_outbox (
    event_id UUID PRIMARY KEY,
    event_type VARCHAR(255) NOT NULL,
    source_module VARCHAR(100),
    occurred_at TIMESTAMP WITH TIME ZONE NOT NULL,
    payload TEXT NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    attempts INTEGER NOT NULL DEFAULT 0,
    last_error TEXT,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    published_at TIMESTAMP WITH TIME ZONE
);
CREATE INDEX idx_domain_event_outbox_pending
    ON domain_event_outbox (status, occurred_at, event_id);
