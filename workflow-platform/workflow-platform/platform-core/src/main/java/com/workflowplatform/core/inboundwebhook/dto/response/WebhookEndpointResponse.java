package com.workflowplatform.core.inboundwebhook.dto.response;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record WebhookEndpointResponse(
    UUID id,
    UUID environmentId,
    String name,
    String description,
    String provider,
    String pathSecret,
    String publicUrl,
    String checksumKeyPrefix,
    String signatureHeader,
    String signatureAlgorithm,
    String actionType,
    String targetProcessKey,
    String targetMessageName,
    String targetSignalName,
    Map<String, String> payloadMapping,
    List<String> ipAllowlist,
    Integer rateLimitPerMin,
    boolean enabled,
    UUID ownerTeamId,
    UUID createdBy,
    Instant createdAt,
    Instant updatedAt,
    Instant disabledAt) {

  public WebhookEndpointResponse {
    payloadMapping = payloadMapping == null ? Map.of() : Map.copyOf(payloadMapping);
    ipAllowlist = ipAllowlist == null ? List.of() : List.copyOf(ipAllowlist);
  }
}
