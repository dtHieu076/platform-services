package com.workflowplatform.core.processinstance;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;
import java.util.UUID;

/**
 * Repository for the process_instances shadow table (UC-13 -> UC-20).
 * Standard CRUD + Specification for UC-15 dynamic filtering, plus a custom
 * fragment for aggregate counts, bulk status transitions and reporting queries.
 */
public interface ProcessInstanceRepository extends JpaRepository<ProcessInstanceEntity, UUID>,
        JpaSpecificationExecutor<ProcessInstanceEntity>, ProcessInstanceRepositoryCustom {

    Optional<ProcessInstanceEntity> findByIdAndEnvironmentId(UUID id, UUID environmentId);

    Optional<ProcessInstanceEntity> findByZeebeProcessInstanceKey(long zeebeProcessInstanceKey);

    long countByProcessDefinitionIdAndStatus(UUID processDefinitionId, String status);

    long countByEnvironmentIdAndStatus(UUID environmentId, String status);
}
