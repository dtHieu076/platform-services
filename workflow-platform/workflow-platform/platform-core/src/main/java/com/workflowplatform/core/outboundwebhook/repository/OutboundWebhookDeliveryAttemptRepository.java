package com.workflowplatform.core.outboundwebhook.repository;

import com.workflowplatform.core.outboundwebhook.entity.OutboundWebhookDeliveryAttemptEntity;
import java.time.Instant;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface OutboundWebhookDeliveryAttemptRepository
    extends JpaRepository<OutboundWebhookDeliveryAttemptEntity, UUID>,
        JpaSpecificationExecutor<OutboundWebhookDeliveryAttemptEntity> {

  @Query(
      value =
          """
          select percentile_cont(0.95)
          within group (
              order by latency_ms
          )
          from outbound_webhook_delivery_attempts
          where endpoint_id = :endpointId
            and occurred_at >= :since
          """,
      nativeQuery = true)
  Double calculateP95Latency(UUID endpointId, Instant since);

  long countByEndpointIdAndOccurredAtAfter(UUID endpointId, Instant since);

  @Modifying
  @Query(
      """
      delete from OutboundWebhookDeliveryAttemptEntity attempt
      where attempt.occurredAt < :before
      """)
  int deleteByOccurredAtBefore(Instant before);
}
