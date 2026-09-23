-- ServiceHealthCheckJpaEntity.latencyMs is java.lang.Long.
-- PostgreSQL INTEGER maps to JDBC INTEGER, while Hibernate expects JDBC BIGINT.
ALTER TABLE service_health_checks
    ALTER COLUMN latency_ms TYPE BIGINT
    USING latency_ms::BIGINT;
