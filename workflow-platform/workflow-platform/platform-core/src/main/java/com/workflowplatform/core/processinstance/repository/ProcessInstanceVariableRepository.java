package com.workflowplatform.core.processinstance.repository;

import com.workflowplatform.core.processinstance.entity.ProcessInstanceVariableEntity;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProcessInstanceVariableRepository
    extends JpaRepository<ProcessInstanceVariableEntity, UUID> {

  List<ProcessInstanceVariableEntity> findByProcessInstanceId(UUID processInstanceId);

  List<ProcessInstanceVariableEntity> findByProcessInstanceIdAndScopeElementInstanceKeyIn(
      UUID processInstanceId, Collection<Long> scopeElementInstanceKeys);

  Optional<ProcessInstanceVariableEntity>
      findByProcessInstanceIdAndVariableNameAndScopeElementInstanceKey(
          UUID processInstanceId, String variableName, Long scopeElementInstanceKey);
}
