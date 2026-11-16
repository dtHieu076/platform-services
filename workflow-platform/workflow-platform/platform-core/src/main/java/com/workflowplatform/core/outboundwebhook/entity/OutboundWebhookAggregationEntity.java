package com.workflowplatform.core.outboundwebhook.entity;

import jakarta.persistence.*;
import java.time.*;
import java.util.*;
import lombok.*;

@Entity
@Table(
    name = "outbound_webhook_aggregations",
    uniqueConstraints =
        @UniqueConstraint(
            name = "uq_owag_bucket",
            columnNames = {"subscription_id", "group_key", "window_start"}))
@Getter
@NoArgsConstructor
public class OutboundWebhookAggregationEntity {
  @Id private UUID id;

  @Column(name = "subscription_id", nullable = false)
  private UUID subscriptionId;

  @Column(name = "group_key", nullable = false, length = 500)
  private String groupKey;

  @Column(name = "window_start", nullable = false)
  private Instant windowStart;

  @Column(name = "window_end", nullable = false)
  private Instant windowEnd;

  @Column(name = "event_count", nullable = false)
  private long eventCount;

  @Column(nullable = false)
  private boolean emitted;

  @Column(name = "cooldown_until")
  private Instant cooldownUntil;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;

  public static OutboundWebhookAggregationEntity create(
      UUID subscription, String group, Instant start, Instant end, Instant now) {
    var a = new OutboundWebhookAggregationEntity();
    a.id = UUID.randomUUID();
    a.subscriptionId = subscription;
    a.groupKey = group;
    a.windowStart = start;
    a.windowEnd = end;
    a.updatedAt = now;
    return a;
  }

  public boolean record(int threshold, int cooldown, Instant now) {
    eventCount++;
    updatedAt = now;
    if (!emitted
        && eventCount >= threshold
        && (cooldownUntil == null || !cooldownUntil.isAfter(now))) {
      emitted = true;
      cooldownUntil = now.plusSeconds(Math.max(0, cooldown));
      return true;
    }
    return false;
  }
}
