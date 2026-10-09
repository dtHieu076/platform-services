package com.workflowplatform.core.processdefinition.infrastructure.persistence.repository;

import com.workflowplatform.core.processdefinition.infrastructure.persistence.entity.ProcessDefinitionJpaEntity;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface ProcessDefinitionSpringDataRepository
    extends JpaRepository<ProcessDefinitionJpaEntity, UUID>,
        JpaSpecificationExecutor<ProcessDefinitionJpaEntity> {

  boolean existsByEnvironmentIdAndBpmnProcessIdAndArchivedAtIsNull(
      UUID environmentId, String bpmnProcessId);

  Optional<ProcessDefinitionJpaEntity> findByEnvironmentIdAndBpmnProcessIdAndArchivedAtIsNull(
      UUID environmentId, String bpmnProcessId);

  Optional<ProcessDefinitionJpaEntity> findByIdAndEnvironmentId(UUID id, UUID environmentId);
}
