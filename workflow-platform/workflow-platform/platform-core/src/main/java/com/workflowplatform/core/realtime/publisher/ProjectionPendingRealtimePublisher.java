package com.workflowplatform.core.realtime.publisher;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.projection.ProjectionOutboxRegistry;
import com.workflowplatform.core.realtime.UiRealtimePublisher;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(
    name = "platform.realtime.projection-pending.enabled",
    havingValue = "true",
    matchIfMissing = true)
public class ProjectionPendingRealtimePublisher {

  private final ProjectionOutboxRegistry outbox;
  private final UiRealtimePublisher realtime;

  @Scheduled(fixedDelayString = "${platform.realtime.projection-pending.interval-ms:500}")
  public void publish() {
    try {
      var shards = outbox.exactPendingCountsByShard();

      long totalPending =
          shards.stream().mapToLong(ProjectionOutboxRegistry.ShardPendingCount::pendingCount).sum();

      Map<String, Object> payload = new HashMap<>();
      payload.put("totalPendingCount", totalPending);
      payload.put("physicalShardCount", shards.size());
      payload.put("projectionTotalProjected", outbox.totalProjected());
      payload.put("projectionTotalFailed", outbox.totalFailed());
      payload.put("countAccuracy", "EXACT_PER_SHARD");
      payload.put("sampledAt", Instant.now().toString());
      payload.put("shards", shards);

      realtime.publishZeebeExportProjectionStatus(payload);

    } catch (RuntimeException e) {
      log.warn("projection_realtime_publish_failed error={}", e.getMessage());
    }
  }
}
