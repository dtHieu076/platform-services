package com.workflowplatform.core.processinstance.infrastructure.persistence.repository;

import com.workflowplatform.core.processinstance.infrastructure.persistence.entity.ProcessInstanceJpaEntity;
import java.util.*;
import org.springframework.data.jpa.repository.*;

public interface ProcessInstanceSpringDataRepository
    extends JpaRepository<ProcessInstanceJpaEntity, UUID>,
        JpaSpecificationExecutor<ProcessInstanceJpaEntity> {
  Optional<ProcessInstanceJpaEntity> findByIdAndEnvironmentId(UUID id, UUID environmentId);

  Optional<ProcessInstanceJpaEntity> findByZeebeProcessInstanceKey(Long zeebeProcessInstanceKey);

  long countByProcessDefinitionIdAndStatus(UUID processDefinitionId, String status);

  long countByEnvironmentIdAndStatus(UUID environmentId, String status);
}
