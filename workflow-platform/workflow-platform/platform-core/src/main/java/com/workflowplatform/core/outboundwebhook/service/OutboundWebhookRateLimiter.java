package com.workflowplatform.core.outboundwebhook.service;

import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;

@Component
public class OutboundWebhookRateLimiter {

  private final ConcurrentHashMap<UUID, Window> windows = new ConcurrentHashMap<>();

  public Decision acquire(UUID endpointId, int limitPerSecond, Instant now) {
    if (endpointId == null) {
      throw new IllegalArgumentException("OUTBOUND_WEBHOOK_ENDPOINT_ID_REQUIRED");
    }

    if (now == null) {
      throw new IllegalArgumentException("OUTBOUND_WEBHOOK_RATE_LIMIT_TIME_REQUIRED");
    }

    if (limitPerSecond <= 0) {
      return Decision.permit();
    }

    long epochSecond = now.getEpochSecond();

    Window updated =
        windows.compute(
            endpointId,
            (key, current) -> {
              if (current == null || current.epochSecond() != epochSecond) {
                return new Window(epochSecond, 1);
              }

              return new Window(epochSecond, current.count() + 1);
            });

    if (updated.count() <= limitPerSecond) {
      return Decision.permit();
    }

    return Decision.rejectUntil(Instant.ofEpochSecond(epochSecond + 1));
  }

  public void clear(UUID endpointId) {
    if (endpointId != null) {
      windows.remove(endpointId);
    }
  }

  public record Decision(boolean allowed, Instant retryAt) {

    public Decision {
      if (allowed && retryAt != null) {
        throw new IllegalArgumentException("OUTBOUND_WEBHOOK_ALLOWED_DECISION_HAS_RETRY_TIME");
      }

      if (!allowed && retryAt == null) {
        throw new IllegalArgumentException(
            "OUTBOUND_WEBHOOK_REJECTED_DECISION_REQUIRES_RETRY_TIME");
      }
    }

    public static Decision permit() {
      return new Decision(true, null);
    }

    public static Decision rejectUntil(Instant retryAt) {
      return new Decision(false, retryAt);
    }
  }

  private record Window(long epochSecond, int count) {}
}
