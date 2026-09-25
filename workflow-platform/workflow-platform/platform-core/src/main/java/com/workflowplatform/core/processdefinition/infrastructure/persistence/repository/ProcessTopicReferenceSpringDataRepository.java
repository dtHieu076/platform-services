package com.workflowplatform.core.processdefinition.infrastructure.persistence.repository;

import com.workflowplatform.core.processdefinition.infrastructure.persistence.entity.ProcessTopicReferenceJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProcessTopicReferenceSpringDataRepository
        extends JpaRepository<
                ProcessTopicReferenceJpaEntity,
                UUID
        > {

    Optional<ProcessTopicReferenceJpaEntity>
            findByProcessDefinitionVersionIdAndElementId(
                    UUID processDefinitionVersionId,
                    String elementId
            );

    List<ProcessTopicReferenceJpaEntity>
            findByProcessDefinitionVersionIdOrderByElementIdAsc(
                    UUID processDefinitionVersionId
            );

    List<ProcessTopicReferenceJpaEntity>
            findByProcessDefinitionIdOrderByCreatedAtAsc(
                    UUID processDefinitionId
            );

    List<ProcessTopicReferenceJpaEntity>
            findByTopicIdOrderByCreatedAtAsc(
                    UUID topicId
            );
}