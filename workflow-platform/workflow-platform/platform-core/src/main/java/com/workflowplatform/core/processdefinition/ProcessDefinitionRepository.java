package com.workflowplatform.core.processdefinition;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;
import java.util.UUID;

/**
 * Repository for process_definitions. Standard CRUD + Specification support
 * for UC-02 dynamic filtering, plus a custom fragment for cross-entity
 * lookups (team scoping, orphan-owner detection).
 */
public interface ProcessDefinitionRepository extends JpaRepository<ProcessDefinitionEntity, UUID>,
        JpaSpecificationExecutor<ProcessDefinitionEntity>, ProcessDefinitionRepositoryCustom {

    Optional<ProcessDefinitionEntity> findByEnvironmentIdAndBpmnProcessIdAndArchivedAtIsNull(UUID environmentId, String bpmnProcessId);

    Optional<ProcessDefinitionEntity> findByIdAndEnvironmentId(UUID id, UUID environmentId);

    boolean existsByOwnerTeamIdAndArchivedAtIsNull(UUID ownerTeamId);
}
