package com.workflowplatform.core.inboundwebhook.repository;

import com.workflowplatform.core.inboundwebhook.entity.WebhookEventEntity;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface WebhookEventRepository
    extends JpaRepository<WebhookEventEntity, UUID>, JpaSpecificationExecutor<WebhookEventEntity> {

  Optional<WebhookEventEntity> findByIdAndEndpointIdAndEnvironmentId(
      UUID id, UUID endpointId, UUID environmentId);

  @Query(
      "SELECT COUNT(e) > 0 FROM WebhookEventEntity e "
          + "WHERE e.endpointId = :endpointId AND e.dedupKey = :dedupKey "
          + "AND e.status = :status")
  boolean existsByEndpointIdAndDedupKeyAndStatus(
      @Param("endpointId") UUID endpointId,
      @Param("dedupKey") String dedupKey,
      @Param("status") String status);

  Page<WebhookEventEntity> findByEndpointIdOrderByReceivedAtDesc(
      UUID endpointId, Pageable pageable);

  @Query(
      "SELECT COUNT(e) FROM WebhookEventEntity e "
          + "WHERE e.endpointId = :endpointId AND e.receivedAt >= :since")
  long countSince(@Param("endpointId") UUID endpointId, @Param("since") Instant since);

  @Query(
      "SELECT COUNT(e) FROM WebhookEventEntity e "
          + "WHERE e.endpointId = :endpointId AND e.status = :status "
          + "AND e.receivedAt >= :since")
  long countByStatusSince(
      @Param("endpointId") UUID endpointId,
      @Param("status") String status,
      @Param("since") Instant since);

  @Query(
      "SELECT COUNT(e) FROM WebhookEventEntity e "
          + "WHERE e.endpointId = :endpointId AND e.status IN :statuses "
          + "AND e.receivedAt >= :since")
  long countByStatusInSince(
      @Param("endpointId") UUID endpointId,
      @Param("statuses") java.util.Collection<String> statuses,
      @Param("since") Instant since);

  @Modifying
  @Query("DELETE FROM WebhookEventEntity e WHERE e.receivedAt < :cutoff")
  int deleteOlderThan(@Param("cutoff") Instant cutoff);
}
