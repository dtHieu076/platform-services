package com.workflowplatform.core.processdefinition.repository;

import com.workflowplatform.core.processdefinition.entity.ProcessTopicReferenceEntity;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProcessTopicReferenceRepository
    extends JpaRepository<ProcessTopicReferenceEntity, UUID> {

  Optional<ProcessTopicReferenceEntity> findByProcessDefinitionVersionIdAndElementId(
      UUID processDefinitionVersionId, String elementId);

  List<ProcessTopicReferenceEntity> findByProcessDefinitionVersionIdOrderByElementIdAsc(
      UUID processDefinitionVersionId);

  List<ProcessTopicReferenceEntity> findByProcessDefinitionIdOrderByCreatedAtAsc(
      UUID processDefinitionId);

  List<ProcessTopicReferenceEntity> findByTopicIdOrderByCreatedAtAsc(UUID topicId);
}
