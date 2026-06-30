package com.workflow_platform.core.processinstance;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ProcessInstanceRepository extends JpaRepository<ProcessInstanceEntity, UUID> {
    Optional<ProcessInstanceEntity> findByCamundaInstanceId(String camundaInstanceId);
    List<ProcessInstanceEntity> findByEnvironmentIdAndStatus(UUID environmentId, String status);
    List<ProcessInstanceEntity> findByProcessDefinitionIdAndStatus(UUID processDefinitionId, String status);
    Optional<ProcessInstanceEntity> findByBusinessKey(String businessKey);
    List<ProcessInstanceEntity> findByStartedByServiceId(UUID startedByServiceId);
}
