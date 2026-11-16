package com.workflowplatform.core.outboundwebhook.dto;

import com.workflowplatform.core.outboundwebhook.entity.*;
import java.time.*;
import java.util.*;

public final class OutboundWebhookDeliveryDto {
  private OutboundWebhookDeliveryDto() {}

  public record Overview(
      long activeEndpoints,
      long pausedEndpoints,
      long autoPausedEndpoints,
      long activeSubscriptions,
      long delivered24h,
      long attempts24h,
      long deadLetters,
      double successRate24h,
      Double p95LatencyMs,
      Instant oldestPendingAt) {}

  public record AttemptResponse(
      UUID id,
      UUID eventId,
      UUID subscriptionId,
      UUID endpointId,
      int attemptNumber,
      String targetUrl,
      Integer httpStatus,
      long latencyMs,
      String responseBodyPreview,
      String errorMessage,
      String failureClass,
      Instant occurredAt) {
    public static AttemptResponse from(OutboundWebhookDeliveryAttemptEntity a) {
      return new AttemptResponse(
          a.getId(),
          a.getEventId(),
          a.getSubscriptionId(),
          a.getEndpointId(),
          a.getAttemptNumber(),
          a.getTargetUrl(),
          a.getHttpStatus(),
          a.getLatencyMs(),
          a.getResponseBodyPreview(),
          a.getErrorMessage(),
          a.getFailureClass() == null ? null : a.getFailureClass().name(),
          a.getOccurredAt());
    }
  }

  public record DeadLetterResponse(
      UUID id,
      UUID sourceEventId,
      UUID subscriptionId,
      UUID endpointId,
      String eventType,
      int attemptCount,
      Integer lastHttpStatus,
      String lastFailureReason,
      Instant occurredAt,
      Instant updatedAt) {
    public static DeadLetterResponse from(OutboundWebhookEventEntity e) {
      return new DeadLetterResponse(
          e.getId(),
          e.getSourceEventId(),
          e.getSubscriptionId(),
          e.getEndpointId(),
          e.getEventType(),
          e.getAttemptCount(),
          e.getLastHttpStatus(),
          e.getLastFailureReason(),
          e.getOccurredAt(),
          e.getUpdatedAt());
    }
  }

  public record PageResponse<T>(List<T> items, long totalItems, int page, int pageSize) {}

  public record ReplayRequest(String reason) {}

  public record ReplayResult(int replayed) {}

  public record Metrics(
      long delivered24h,
      long attempts24h,
      long deadLetters,
      double successRate24h,
      Double p95LatencyMs,
      Instant oldestPendingAt) {}
}
