package com.workflowplatform.core.integration.domain.model;

import com.workflowplatform.core.integration.domain.valueobject.HealthStatus;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record ServiceHealthCheck(
        UUID id,
        UUID serviceId,
        HealthStatus status,
        String message,
        Long latencyMs,
        Map<String, Object> metadata,
        Instant checkedAt) {
    public static ServiceHealthCheck record(UUID serviceId, String status, String message, Long latencyMs, Map<String, Object> metadata, Instant now) {
        return new ServiceHealthCheck(UUID.randomUUID(), serviceId, HealthStatus.from(status), message, latencyMs, metadata == null ? Map.of() : Map.copyOf(metadata), now);
    }
}
