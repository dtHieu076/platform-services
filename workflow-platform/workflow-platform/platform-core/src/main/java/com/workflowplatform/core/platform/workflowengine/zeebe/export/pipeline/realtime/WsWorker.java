package com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.realtime;

import com.workflowplatform.core.realtime.UiRealtimePublisher;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Drain WsCoalescingQueue mỗi 100ms và push qua UiRealtimePublisher. Chạy hoàn toàn async — batch
 * pipeline không block chờ WS.
 */
@Component
@RequiredArgsConstructor
public class WsWorker {

  private static final Logger LOG = LoggerFactory.getLogger(WsWorker.class);
  private static final int BATCH_SIZE = 500;

  private final WsCoalescingQueue queue;
  private final UiRealtimePublisher publisher;

  @Scheduled(fixedDelayString = "${platform.zeebe-export.ws-queue.poll-interval-ms:100}")
  public void drainAndPublish() {
    List<WsUpdate> updates = queue.drain(BATCH_SIZE);
    if (updates.isEmpty()) return;

    int pushed = 0;
    int failed = 0;
    for (WsUpdate u : updates) {
      try {
        dispatch(u);
        pushed++;
      } catch (RuntimeException e) {
        failed++;
        LOG.warn(
            "ws_push_failed env={} instance={} type={} error={}",
            u.environmentId(),
            u.instanceId(),
            u.eventType(),
            e.getMessage());
      }
    }

    if (failed > 0) {
      LOG.info("ws_worker_cycle pushed={} failed={}", pushed, failed);
    }
  }

  private void dispatch(WsUpdate u) {
    switch (u.eventType()) {
      case INSTANCE_STATUS ->
          publisher.publishInstanceStatus(
              u.environmentId(),
              u.instanceId(),
              asString(u.payload().get("status")),
              asInt(u.payload().get("activeElements")),
              asInstant(u.payload().get("endTime")));

      case ELEMENT_ACTIVATED ->
          publisher.publishElementActivated(
              u.environmentId(),
              u.instanceId(),
              asString(u.payload().get("elementId")),
              asString(u.payload().get("elementName")),
              asString(u.payload().get("elementType")),
              asLong(u.payload().get("elementInstanceKey")),
              asInstant(u.payload().get("occurredAt")));

      case ELEMENT_COMPLETED ->
          publisher.publishElementCompleted(
              u.environmentId(),
              u.instanceId(),
              asString(u.payload().get("elementId")),
              asString(u.payload().get("elementName")),
              asString(u.payload().get("elementType")),
              asLong(u.payload().get("elementInstanceKey")),
              asString(u.payload().get("state")),
              asInstant(u.payload().get("occurredAt")));

      case VARIABLE_UPDATED -> {
        @SuppressWarnings("unchecked")
        Map<String, Object> value = (Map<String, Object>) u.payload().get("value");
        if (value == null) value = Map.of();
        publisher.publishVariableUpdated(
            u.environmentId(),
            u.instanceId(),
            asString(u.payload().get("variableName")),
            value,
            asLong(u.payload().get("scopeElementInstanceKey")),
            asInstant(u.payload().get("occurredAt")));
      }

      case USER_TASK_UPDATED -> {
        // Nếu UiRealtimePublisher không có method này, log debug và bỏ qua.
        LOG.debug(
            "ws_user_task_update env={} instance={} payload={}",
            u.environmentId(),
            u.instanceId(),
            u.payload());
      }
    }
  }

  // Helper ép kiểu an toàn
  private static String asString(Object v) {
    return v == null ? null : v.toString();
  }

  private static Long asLong(Object v) {
    if (v == null) return null;
    if (v instanceof Number n) return n.longValue();
    try {
      return Long.parseLong(v.toString());
    } catch (RuntimeException e) {
      return null;
    }
  }

  private static Integer asInt(Object v) {
    if (v == null) return null;
    if (v instanceof Number n) return n.intValue();
    try {
      return Integer.parseInt(v.toString());
    } catch (RuntimeException e) {
      return null;
    }
  }

  private static java.time.Instant asInstant(Object v) {
    if (v == null) return null;
    if (v instanceof java.time.Instant i) return i;
    if (v instanceof java.time.temporal.TemporalAccessor) {
      try {
        return java.time.Instant.from((java.time.temporal.TemporalAccessor) v);
      } catch (RuntimeException e) {
        return null;
      }
    }
    try {
      return java.time.Instant.parse(v.toString());
    } catch (RuntimeException e) {
      return null;
    }
  }
}
