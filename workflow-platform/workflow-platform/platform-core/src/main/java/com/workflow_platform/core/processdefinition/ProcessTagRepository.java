package com.workflow_platform.core.processdefinition;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import java.util.UUID;
import java.util.List;

public interface ProcessTagRepository extends JpaRepository<ProcessTagEntity, UUID> {
    Optional<ProcessTagEntity> findByProcessDefinitionIdAndTag(UUID processDefinitionId, String tag);

    List<ProcessTagEntity> findByProcessDefinitionId(UUID processDefinitionId);
}
