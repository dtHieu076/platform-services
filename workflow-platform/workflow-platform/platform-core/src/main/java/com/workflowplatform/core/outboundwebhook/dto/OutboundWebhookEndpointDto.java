package com.workflowplatform.core.outboundwebhook.dto;

import com.workflowplatform.core.outboundwebhook.entity.OutboundWebhookEndpointEntity;
import jakarta.validation.constraints.*;
import java.time.*;
import java.util.*;

public final class OutboundWebhookEndpointDto {
  private OutboundWebhookEndpointDto() {}

  public record CreateRequest(
      @NotBlank @Size(max = 255) String name,
      @Size(max = 2000) String description,
      @NotBlank String targetUrl,
      @NotNull UUID ownerTeamId,
      @Min(1) @Max(1000) Integer rateLimitPerSecond,
      @Min(1000) @Max(60000) Integer timeoutMs) {}

  public record UpdateRequest(
      @NotBlank @Size(max = 255) String name,
      @Size(max = 2000) String description,
      @NotBlank String targetUrl,
      @NotNull UUID ownerTeamId,
      @Min(1) @Max(1000) Integer rateLimitPerSecond,
      @Min(1000) @Max(60000) Integer timeoutMs) {}

  public record RotateSecretRequest(String reason, Integer gracePeriodMinutes) {}

  public record TestRequest(Map<String, Object> samplePayload) {}

  public record Response(
      UUID id,
      UUID environmentId,
      String name,
      String description,
      String targetUrl,
      UUID ownerTeamId,
      int rateLimitPerSecond,
      int timeoutMs,
      String secretPrefix,
      String status,
      int consecutiveFailures,
      Instant lastSuccessAt,
      Instant lastFailureAt,
      String lastFailureReason,
      Instant createdAt,
      Instant updatedAt) {
    public static Response from(OutboundWebhookEndpointEntity e) {
      return new Response(
          e.getId(),
          e.getEnvironmentId(),
          e.getName(),
          e.getDescription(),
          e.getTargetUrl(),
          e.getOwnerTeamId(),
          e.getRateLimitPerSecond(),
          e.getTimeoutMs(),
          e.getSecretPrefix(),
          e.getStatus().name(),
          e.getConsecutiveFailures(),
          e.getLastSuccessAt(),
          e.getLastFailureAt(),
          e.getLastFailureReason(),
          e.getCreatedAt(),
          e.getUpdatedAt());
    }
  }

  public record CreatedResponse(Response endpoint, String fullSecret) {}

  public record TestResponse(
      Integer httpStatus,
      long latencyMs,
      boolean reachable,
      String responsePreview,
      String error) {}

  public record PageResponse(List<Response> items, long totalItems, int page, int pageSize) {}
}
