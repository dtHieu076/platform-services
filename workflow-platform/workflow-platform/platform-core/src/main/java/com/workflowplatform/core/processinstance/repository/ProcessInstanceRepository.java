package com.workflowplatform.core.processinstance.repository;

import com.workflowplatform.core.processinstance.entity.ProcessInstanceEntity;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface ProcessInstanceRepository
    extends JpaRepository<ProcessInstanceEntity, UUID>,
        JpaSpecificationExecutor<ProcessInstanceEntity> {

  Optional<ProcessInstanceEntity> findByIdAndEnvironmentId(UUID id, UUID environmentId);

  Optional<ProcessInstanceEntity> findByZeebeProcessInstanceKey(Long zeebeProcessInstanceKey);

  long countByProcessDefinitionIdAndStatus(UUID processDefinitionId, String status);

  long countByEnvironmentIdAndStatus(UUID environmentId, String status);

}
