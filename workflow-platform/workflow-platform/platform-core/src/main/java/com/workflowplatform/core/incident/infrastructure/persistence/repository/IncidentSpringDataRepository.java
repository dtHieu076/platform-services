package com.workflowplatform.core.incident.infrastructure.persistence.repository;

import com.workflowplatform.core.incident.infrastructure.persistence.entity.IncidentJpaEntity;
import java.util.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface IncidentSpringDataRepository
    extends JpaRepository<IncidentJpaEntity, UUID>, JpaSpecificationExecutor<IncidentJpaEntity> {

  List<IncidentJpaEntity> findByProcessInstanceIdAndStatus(UUID processInstanceId, String status);

  List<IncidentJpaEntity> findByProcessInstanceIdOrderByCreatedAtAsc(UUID processInstanceId);

  long countByProcessInstanceIdAndStatus(UUID processInstanceId, String status);

  long countByProcessDefinitionIdAndStatus(UUID processDefinitionId, String status);

  Optional<IncidentJpaEntity> findByZeebeIncidentKey(Long zeebeIncidentKey);

  @Query(
      "select i from IncidentJpaEntity i where i.processInstanceId = :instanceId and"
          + " i.elementInstanceKey in :keys")
  List<IncidentJpaEntity> findByProcessInstanceIdAndElementInstanceKeyIn(
      @Param("instanceId") UUID instanceId, @Param("keys") Collection<Long> keys);
}
