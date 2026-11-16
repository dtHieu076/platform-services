package com.workflowplatform.core.outboundwebhook.repository;

import com.workflowplatform.core.outboundwebhook.entity.OutboundWebhookEndpointEntity;
import java.util.*;
import org.springframework.data.jpa.repository.*;

public interface OutboundWebhookEndpointRepository
    extends JpaRepository<OutboundWebhookEndpointEntity, UUID>,
        JpaSpecificationExecutor<OutboundWebhookEndpointEntity> {
  Optional<OutboundWebhookEndpointEntity> findByIdAndEnvironmentIdAndDeletedAtIsNull(
      UUID id, UUID environmentId);

  boolean existsByEnvironmentIdAndNameIgnoreCaseAndDeletedAtIsNull(UUID env, String name);

  List<OutboundWebhookEndpointEntity> findByStatusAndDeletedAtIsNull(
      com.workflowplatform.core.outboundwebhook.entity.enums.OutboundWebhookStatus status);
}
