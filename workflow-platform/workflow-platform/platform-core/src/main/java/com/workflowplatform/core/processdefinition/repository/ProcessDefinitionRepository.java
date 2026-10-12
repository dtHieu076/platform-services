package com.workflowplatform.core.processdefinition.repository;

import com.workflowplatform.core.processdefinition.entity.ProcessDefinitionEntity;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface ProcessDefinitionRepository
    extends JpaRepository<ProcessDefinitionEntity, UUID>,
        JpaSpecificationExecutor<ProcessDefinitionEntity> {

  boolean existsByEnvironmentIdAndBpmnProcessIdAndArchivedAtIsNull(
      UUID environmentId, String bpmnProcessId);

  Optional<ProcessDefinitionEntity> findByEnvironmentIdAndBpmnProcessIdAndArchivedAtIsNull(
      UUID environmentId, String bpmnProcessId);

  Optional<ProcessDefinitionEntity> findByIdAndEnvironmentId(UUID id, UUID environmentId);
}
