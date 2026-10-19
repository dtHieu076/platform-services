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
      value =
          """
          SELECT i.* FROM incident_projection i
          JOIN job_projection j ON j.zeebe_key = i.zeebe_job_key
          WHERE j.locked_by_service_id = :serviceId
          """,
      nativeQuery = true)
  Page<IncidentEntity> findByLockedByServiceId(
      @Param("serviceId") UUID serviceId, Pageable pageable);

  @Query(
      value =
          """
          SELECT i.*
          FROM incident_projection i
          JOIN job_projection j ON j.zeebe_key = i.zeebe_job_key
          WHERE j.environment_id = :environmentId
            AND j.locked_by_service_id = :serviceId
            AND j.worker_instance_id IN (:workerIds)
            AND i.status IN ('open', 'retrying')
          ORDER BY i.created_at DESC
          """,
      nativeQuery = true)
  List<IncidentEntity> findUnresolvedByWorkers(
      @Param("environmentId") UUID environmentId,
      @Param("serviceId") UUID serviceId,
      @Param("workerIds") Collection<String> workerIds);
}
