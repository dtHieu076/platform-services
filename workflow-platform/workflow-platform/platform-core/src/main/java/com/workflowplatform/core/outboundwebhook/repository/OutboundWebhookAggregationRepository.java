package com.workflowplatform.core.outboundwebhook.repository;

import com.workflowplatform.core.outboundwebhook.entity.OutboundWebhookAggregationEntity;
import jakarta.persistence.LockModeType;
import java.time.*;
import java.util.*;
import org.springframework.data.jpa.repository.*;

public interface OutboundWebhookAggregationRepository
    extends JpaRepository<OutboundWebhookAggregationEntity, UUID> {
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  Optional<OutboundWebhookAggregationEntity> findBySubscriptionIdAndGroupKeyAndWindowStart(
      UUID subscriptionId, String groupKey, Instant windowStart);

  int deleteByWindowEndBefore(Instant before);
}
