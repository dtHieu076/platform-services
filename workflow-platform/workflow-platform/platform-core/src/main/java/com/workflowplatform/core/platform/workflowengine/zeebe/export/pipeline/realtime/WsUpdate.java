package com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.realtime;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * 1 update WebSocket cần đẩy cho client. Coalesce theo (environmentId, instanceId, eventType).
 *
 * <p>Không dùng record đầy đủ vì mỗi loại event có payload khác nhau — dùng Map chung. Type
 * discriminator là {@link WsEventType}.
 */
public record WsUpdate(
    UUID environmentId,
    UUID instanceId,
    WsEventType eventType,
    Map<String, Object> payload,
    Instant occurredAt) {

  public WsUpdate {
    if (environmentId == null || instanceId == null || eventType == null) {
      throw new IllegalArgumentException("environmentId, instanceId, eventType required");
    }
    payload = payload == null ? Map.of() : Map.copyOf(payload);
    occurredAt = occurredAt == null ? Instant.now() : occurredAt;
  }

  /** Coalescing key — dùng trong WsCoalescingQueue. */
  public String coalesceKey() {
    return environmentId + ":" + instanceId + ":" + eventType.name();
  }

  public enum WsEventType {
    INSTANCE_STATUS,
    ELEMENT_ACTIVATED,
    ELEMENT_COMPLETED,
    VARIABLE_UPDATED,
    USER_TASK_UPDATED
  }
}
