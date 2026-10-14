package com.workflowplatform.core.inboundwebhook.dto.response;

import java.time.Instant;
import java.util.UUID;

public record WebhookEventResponse(
    UUID id,
    UUID endpointId,
    Instant receivedAt,
    String httpMethod,
    String sourceIp,
    String status,
    Integer httpResponseCode,
    UUID triggeredInstanceId,
    Integer processingDurationMs,
    String dedupKey) {}
