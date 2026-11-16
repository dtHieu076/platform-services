package com.workflowplatform.core.outboundwebhook.scheduler;

import com.workflowplatform.core.outboundwebhook.service.OutboundWebhookDeliveryService;
import java.time.Duration;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class OutboundWebhookScheduler {

  private final OutboundWebhookDeliveryService deliveryService;

  @Value("${platform.outbound-webhook.dispatch-batch-size:100}")
  private int dispatchBatchSize;

  @Value("${platform.outbound-webhook.lease-recovery-batch-size:100}")
  private int leaseRecoveryBatchSize;

  @Value("${platform.outbound-webhook.delivered-retention-days:30}")
  private int deliveredRetentionDays;

  @Value("${platform.outbound-webhook.dead-letter-retention-days:90}")
  private int deadLetterRetentionDays;

  @Value("${platform.outbound-webhook.attempt-retention-days:30}")
  private int attemptRetentionDays;

  @Scheduled(fixedDelayString = "${platform.outbound-webhook.dispatch-interval-ms:500}")
  public void dispatch() {
    deliveryService.dispatchDue(dispatchBatchSize);
  }

  @Scheduled(fixedDelayString = "${platform.outbound-webhook.lease-recovery-interval-ms:30000}")
  public void recoverExpiredLeases() {
    deliveryService.releaseExpiredLeases(leaseRecoveryBatchSize);
  }

  @Scheduled(fixedDelayString = "${platform.outbound-webhook.health-interval-ms:60000}")
  public void evaluateHealth() {
    deliveryService.checkHealth();
  }

  @Scheduled(cron = "${platform.outbound-webhook.cleanup-cron:0 30 3 * * *}")
  public void cleanup() {
    Instant now = Instant.now();

    deliveryService.cleanup(
        now.minus(Duration.ofDays(deliveredRetentionDays)),
        now.minus(Duration.ofDays(deadLetterRetentionDays)),
        now.minus(Duration.ofDays(attemptRetentionDays)));
  }
}
