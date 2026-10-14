package com.workflowplatform.core.inboundwebhook.dto.response;

import java.time.Instant;

public record WebhookTestResultResponse(
    int httpStatus,
    long responseTimeMs,
    boolean signatureValid,
    boolean triggered,
    String message,
    Instant occurredAt) {}
