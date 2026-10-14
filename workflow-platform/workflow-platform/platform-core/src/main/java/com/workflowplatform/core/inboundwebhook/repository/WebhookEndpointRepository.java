package com.workflowplatform.core.inboundwebhook.repository;

import com.workflowplatform.core.inboundwebhook.entity.WebhookEndpointEntity;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface WebhookEndpointRepository
    extends JpaRepository<WebhookEndpointEntity, UUID>,
        JpaSpecificationExecutor<WebhookEndpointEntity> {

  Optional<WebhookEndpointEntity> findByIdAndEnvironmentIdAndDeletedAtIsNull(
      UUID id, UUID environmentId);

  Optional<WebhookEndpointEntity> findByPathSecretAndDeletedAtIsNull(String pathSecret);

  boolean existsByEnvironmentIdAndNameAndDeletedAtIsNull(UUID environmentId, String name);

  boolean existsByEnvironmentIdAndNameAndDeletedAtIsNullAndIdNot(
      UUID environmentId, String name, UUID id);
}
