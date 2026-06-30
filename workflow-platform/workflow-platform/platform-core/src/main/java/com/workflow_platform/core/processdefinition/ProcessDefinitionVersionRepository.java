package com.workflow_platform.core.processdefinition;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProcessDefinitionVersionRepository extends JpaRepository<ProcessDefinitionVersionEntity, UUID> {
    Optional<ProcessDefinitionVersionEntity> findByProcessDefinitionIdAndVersionNumber(UUID processDefinitionId,
            int versionNumber);

    List<ProcessDefinitionVersionEntity> findByProcessDefinitionId(UUID processDefinitionId);
}
