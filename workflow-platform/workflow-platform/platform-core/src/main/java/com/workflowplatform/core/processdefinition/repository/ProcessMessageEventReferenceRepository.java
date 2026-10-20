package com.workflowplatform.core.processdefinition.repository;

import com.workflowplatform.core.processdefinition.entity.ProcessMessageEventReferenceEntity;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProcessMessageEventReferenceRepository
    extends JpaRepository<ProcessMessageEventReferenceEntity, UUID> {

  Optional<ProcessMessageEventReferenceEntity> findByProcessDefinitionVersionIdAndElementId(
      UUID processDefinitionVersionId, String elementId);

  List<ProcessMessageEventReferenceEntity> findByProcessDefinitionVersionIdOrderByElementIdAsc(
      UUID processDefinitionVersionId);

  List<ProcessMessageEventReferenceEntity> findByProcessDefinitionIdOrderByCreatedAtAsc(
      UUID processDefinitionId);

  List<ProcessMessageEventReferenceEntity> findByWebhookEndpointId(UUID webhookEndpointId);
}
