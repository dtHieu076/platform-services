package com.workflowplatform.core.incident.repository;

import com.workflowplatform.core.incident.entity.IncidentEntity;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface IncidentRepository
    extends JpaRepository<IncidentEntity, UUID>, JpaSpecificationExecutor<IncidentEntity> {

  List<IncidentEntity> findByProcessInstanceIdAndStatus(UUID processInstanceId, String status);

  List<IncidentEntity> findByProcessInstanceIdOrderByCreatedAtAsc(UUID processInstanceId);

  long countByProcessInstanceIdAndStatus(UUID processInstanceId, String status);

  long countByProcessDefinitionIdAndStatus(UUID processDefinitionId, String status);

  Optional<IncidentEntity> findByZeebeIncidentKey(Long zeebeIncidentKey);

  @Query(
      "select i from IncidentEntity i where i.processInstanceId = :instanceId "
          + "and i.elementInstanceKey in :keys")
  List<IncidentEntity> findByProcessInstanceIdAndElementInstanceKeyIn(
      @Param("instanceId") UUID instanceId, @Param("keys") Collection<Long> keys);

  @Query(
      "SELECT i FROM IncidentEntity i WHERE i.jobId IN "
          + "(SELECT j.id FROM JobEntity j WHERE j.lockedByServiceId = :serviceId)")
  Page<IncidentEntity> findByLockedByServiceId(
      @Param("serviceId") UUID serviceId, Pageable pageable);

  @Query(
      """
      SELECT i
      FROM IncidentEntity i
      JOIN JobEntity j ON j.id = i.jobId
      WHERE j.environmentId = :environmentId
        AND j.lockedByServiceId = :serviceId
        AND j.workerInstanceId IN :workerIds
        AND i.status IN ('open', 'retrying')
      ORDER BY i.createdAt DESC
      """)
  List<IncidentEntity> findUnresolvedByWorkers(
      @Param("environmentId") UUID environmentId,
      @Param("serviceId") UUID serviceId,
      @Param("workerIds") Collection<String> workerIds);
}
