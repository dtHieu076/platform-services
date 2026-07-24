package com.workflowplatform.core.processinstance;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Repository for process_instance_variables (shadow table, DB spec section 3.3). */
public interface ProcessInstanceVariableRepository extends JpaRepository<ProcessInstanceVariableEntity, UUID> {

    List<ProcessInstanceVariableEntity> findByProcessInstanceId(UUID processInstanceId);

    Optional<ProcessInstanceVariableEntity> findByProcessInstanceIdAndVariableNameAndScopeElementInstanceKey(
            UUID processInstanceId, String variableName, long scopeElementInstanceKey);
}
