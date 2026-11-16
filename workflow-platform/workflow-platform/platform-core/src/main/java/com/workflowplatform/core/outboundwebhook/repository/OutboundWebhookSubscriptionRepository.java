package com.workflowplatform.core.outboundwebhook.repository;

import com.workflowplatform.core.outboundwebhook.entity.OutboundWebhookSubscriptionEntity;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OutboundWebhookSubscriptionRepository
    extends JpaRepository<OutboundWebhookSubscriptionEntity, UUID>,
        JpaSpecificationExecutor<OutboundWebhookSubscriptionEntity> {

  @Query(
      value =
          """
          SELECT *
          FROM outbound_webhook_subscriptions
          WHERE environment_id = :env
            AND status = 'ACTIVE'
            AND deleted_at IS NULL
            AND jsonb_exists(event_types, CAST(:eventType AS text))
          ORDER BY priority DESC
          """,
      nativeQuery = true)
  List<OutboundWebhookSubscriptionEntity> findCandidates(
      @Param("env") UUID env, @Param("eventType") String eventType);

  Optional<OutboundWebhookSubscriptionEntity> findByIdAndEnvironmentIdAndDeletedAtIsNull(
      UUID id, UUID env);

  List<OutboundWebhookSubscriptionEntity> findByEndpointIdAndDeletedAtIsNull(UUID endpointId);
}
