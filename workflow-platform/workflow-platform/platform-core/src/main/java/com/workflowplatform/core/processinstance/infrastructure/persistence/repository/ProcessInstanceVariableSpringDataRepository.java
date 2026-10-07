package com.workflowplatform.core.processinstance.infrastructure.persistence.repository;

import com.workflowplatform.core.processinstance.infrastructure.persistence.entity.ProcessInstanceVariableJpaEntity;
import java.util.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface ProcessInstanceVariableSpringDataRepository
    extends JpaRepository<ProcessInstanceVariableJpaEntity, UUID> {

  @Query("select v from ProcessInstanceVariableJpaEntity v where v.processInstanceId = :instanceId")
  List<ProcessInstanceVariableJpaEntity> findByProcessInstanceId(
      @Param("instanceId") UUID instanceId);

  @Query(
      "select v from ProcessInstanceVariableJpaEntity v "
          + "where v.processInstanceId = :instanceId and v.scopeElementInstanceKey in :scopes")
  List<ProcessInstanceVariableJpaEntity> findByProcessInstanceIdAndScopeIn(
      @Param("instanceId") UUID instanceId, @Param("scopes") Collection<Long> scopes);

  Optional<ProcessInstanceVariableJpaEntity>
      findByProcessInstanceIdAndVariableNameAndScopeElementInstanceKey(
          UUID processInstanceId, String variableName, Long scopeElementInstanceKey);
}
