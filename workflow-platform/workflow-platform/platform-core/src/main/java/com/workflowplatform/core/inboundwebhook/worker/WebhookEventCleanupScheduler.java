package com.workflowplatform.core.inboundwebhook.worker;

import com.workflowplatform.core.inboundwebhook.repository.WebhookEventRepository;
import com.workflowplatform.core.shared.port.ClockPort;
import java.time.Duration;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Cleanup webhook_events cũ hơn retention window để tránh bảng phình to. Chạy daily 02:30 UTC.
 * Retention mặc định 90 ngày.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class WebhookEventCleanupScheduler {

  private final WebhookEventRepository events;
  private final ClockPort clock;

  @Value("${platform.inbound-webhook.cleanup.retention-days:90}")
  private int retentionDays;

  @Value("${platform.inbound-webhook.cleanup.batch-limit:50000}")
  private int batchLimit;

  @Scheduled(cron = "${platform.inbound-webhook.cleanup.cron:0 30 2 * * *}")
  @Transactional
  public void cleanup() {
    Instant cutoff = clock.now().minus(Duration.ofDays(retentionDays));

    int totalDeleted = 0;
    int batch;
    do {
      batch = events.deleteOlderThan(cutoff);
      totalDeleted += batch;
    } while (batch >= batchLimit && totalDeleted < 1_000_000);

    if (totalDeleted > 0) {
      log.info(
          "webhook_event_cleanup_completed retentionDays={} deleted={}",
          retentionDays,
          totalDeleted);
    } else {
      log.debug("webhook_event_cleanup_noop retentionDays={}", retentionDays);
    }
  }
}
