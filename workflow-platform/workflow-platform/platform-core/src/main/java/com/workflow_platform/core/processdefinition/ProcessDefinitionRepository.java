package com.workflow_platform.core.processdefinition;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProcessDefinitionRepository extends JpaRepository<ProcessDefinitionEntity, UUID> {
    Optional<ProcessDefinitionEntity> findByEnvironmentIdAndCamundaProcessKeyAndArchivedAtIsNull(UUID environmentId, String camundaProcessKey);
    List<ProcessDefinitionEntity> findByEnvironmentId(UUID environmentId);
    List<ProcessDefinitionEntity> findByOwnerTeamId(UUID ownerTeamId);
}
