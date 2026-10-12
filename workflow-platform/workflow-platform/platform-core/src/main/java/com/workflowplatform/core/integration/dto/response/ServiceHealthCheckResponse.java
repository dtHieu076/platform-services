package com.workflowplatform.core.integration.dto.response;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record ServiceHealthCheckResponse(
    UUID id,
    UUID serviceId,
    String status,
    String message,
    Long latencyMs,
    Map<String, Object> metadata,
    Instant checkedAt) {}
