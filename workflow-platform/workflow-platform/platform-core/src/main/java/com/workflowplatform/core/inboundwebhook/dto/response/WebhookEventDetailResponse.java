package com.workflowplatform.core.inboundwebhook.dto.response;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record WebhookEventDetailResponse(
    UUID id,
    UUID endpointId,
    Instant receivedAt,
    String httpMethod,
    String sourceIp,
    String userAgent,
    Map<String, Object> headers,
    String rawBody,
    Integer bodySizeBytes,
    Boolean signatureValid,
    String signatureValue,
    String status,
    Integer httpResponseCode,
    String errorMessage,
    Map<String, Object> mappedVariables,
    UUID triggeredInstanceId,
    Instant triggeredAt,
    Integer processingDurationMs,
    String dedupKey) {

  public WebhookEventDetailResponse {
    headers = headers == null ? Map.of() : Map.copyOf(headers);
    mappedVariables = mappedVariables == null ? Map.of() : Map.copyOf(mappedVariables);
  }
}
