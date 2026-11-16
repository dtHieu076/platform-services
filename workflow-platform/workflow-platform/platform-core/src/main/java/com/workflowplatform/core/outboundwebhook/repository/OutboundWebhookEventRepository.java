package com.workflowplatform.core.outboundwebhook.repository;

import com.workflowplatform.core.outboundwebhook.entity.OutboundWebhookEventEntity;
import com.workflowplatform.core.outboundwebhook.entity.enums.OutboundWebhookEventStatus;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OutboundWebhookEventRepository
    extends JpaRepository<OutboundWebhookEventEntity, UUID>,
        JpaSpecificationExecutor<OutboundWebhookEventEntity> {

  boolean existsBySubscriptionIdAndSourceEventId(UUID subscriptionId, UUID sourceEventId);

  Optional<OutboundWebhookEventEntity> findByIdAndEnvironmentId(UUID id, UUID environmentId);

  @Query(
      value =
          """
          select *
          from outbound_webhook_events
          where status = 'PENDING'
            and next_attempt_at <= :now
            and (
                  lease_until is null
                  or lease_until < :now
                )
          order by next_attempt_at asc
          for update skip locked
          """,
      nativeQuery = true)
  List<OutboundWebhookEventEntity> findDueForUpdate(@Param("now") Instant now, Pageable pageable);

  @Query(
      value =
          """
          select *
          from outbound_webhook_events
          where status = 'PROCESSING'
            and lease_until < :now
          order by lease_until asc
          for update skip locked
          """,
      nativeQuery = true)
  List<OutboundWebhookEventEntity> findExpiredLeasesForUpdate(
      @Param("now") Instant now, Pageable pageable);

  long countByEndpointIdAndStatusAndOccurredAtAfter(
      UUID endpointId, OutboundWebhookEventStatus status, Instant occurredAfter);

  long countByEndpointIdAndStatus(UUID endpointId, OutboundWebhookEventStatus status);

  @Query(
      """
      select min(event.occurredAt)
      from OutboundWebhookEventEntity event
      where event.endpointId = :endpointId
        and event.status = 'PENDING'
      """)
  Instant findOldestPendingAt(@Param("endpointId") UUID endpointId);

  @Modifying
  @Query(
      """
      delete from OutboundWebhookEventEntity event
      where event.status = :status
        and event.updatedAt < :before
        and not exists (
            select attempt.id
            from OutboundWebhookDeliveryAttemptEntity attempt
            where attempt.eventId = event.id
        )
      """)
  int deleteWithoutAttemptsByStatusAndUpdatedAtBefore(
      @Param("status") OutboundWebhookEventStatus status, @Param("before") Instant before);
}
