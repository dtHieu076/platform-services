-- Time-series metrics per service, aggregated daily by Scheduled worker.
CREATE TABLE service_metrics_daily (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    service_id      UUID          NOT NULL REFERENCES services(id) ON DELETE CASCADE,
    metric_date     DATE          NOT NULL,
    total_jobs      BIGINT        NOT NULL DEFAULT 0,
    success_count   BIGINT        NOT NULL DEFAULT 0,
    failure_count   BIGINT        NOT NULL DEFAULT 0,
    p50_ms          INTEGER,
    p95_ms          INTEGER,
    p99_ms          INTEGER,
    avg_ms          INTEGER,
    created_at      TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ   NOT NULL DEFAULT now(),

    CONSTRAINT uq_service_metrics_daily UNIQUE (service_id, metric_date)
);

CREATE INDEX idx_service_metrics_daily_service_date
    ON service_metrics_daily (service_id, metric_date DESC);