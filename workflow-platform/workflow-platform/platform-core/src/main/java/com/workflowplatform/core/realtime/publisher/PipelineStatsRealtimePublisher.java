package com.workflowplatform.core.realtime.publisher;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.admin.PipelineStatsService;
import com.workflowplatform.core.realtime.UiRealtimePublisher;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Scheduler đẩy pipeline stats qua WebSocket định kỳ.
 *
 * <p><b>Tắt/bật:</b> qua property {@code platform.realtime.pipeline-stats.enabled} (mặc định ON).
 *
 * <p><b>Interval:</b> property {@code platform.realtime.pipeline-stats.interval-ms} (mặc định
 * 2000ms).
 *
 * <p><b>Tại sao không dùng {@code fixedRate}:</b> {@code fixedDelay} đảm bảo lần chạy kế tiếp bắt
 * đầu sau khi lần trước kết thúc → tránh chồng lấn nếu DB query chậm.
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(
    name = "platform.realtime.pipeline-stats.enabled",
    havingValue = "true",
    matchIfMissing = true)
public class PipelineStatsRealtimePublisher {

  private final PipelineStatsService pipelineStatsService;
  private final UiRealtimePublisher realtime;

  @Scheduled(fixedDelayString = "${platform.realtime.pipeline-stats.interval-ms:2000}")
  public void publish() {
    try {
      Map<String, Object> payload = pipelineStatsService.snapshotAsMap();
      realtime.publishZeebeExportPipelineStatus(payload);
    } catch (RuntimeException e) {
      // Không để exception làm dừng scheduler — Spring sẽ kill scheduler nếu throw
      log.warn("pipeline_stats_publish_failed error={}", e.getMessage());
    }
  }
}
