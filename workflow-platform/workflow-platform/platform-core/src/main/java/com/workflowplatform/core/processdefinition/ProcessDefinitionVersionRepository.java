package com.workflowplatform.core.processdefinition;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Repository for process_definition_versions (UC-04, UC-09). */
public interface ProcessDefinitionVersionRepository extends JpaRepository<ProcessDefinitionVersionEntity, UUID> {

    Optional<ProcessDefinitionVersionEntity> findByProcessDefinitionIdAndVersionNumber(UUID processDefinitionId, Integer versionNumber);

    List<ProcessDefinitionVersionEntity> findByProcessDefinitionIdOrderByVersionNumberDesc(UUID processDefinitionId);
}
