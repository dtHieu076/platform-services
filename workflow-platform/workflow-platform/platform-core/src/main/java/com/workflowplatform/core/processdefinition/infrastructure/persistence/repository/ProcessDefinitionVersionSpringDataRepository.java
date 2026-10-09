package com.workflowplatform.core.processdefinition.infrastructure.persistence.repository;

import com.workflowplatform.core.processdefinition.infrastructure.persistence.entity.ProcessDefinitionVersionJpaEntity;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProcessDefinitionVersionSpringDataRepository
    extends JpaRepository<ProcessDefinitionVersionJpaEntity, UUID> {

  Optional<ProcessDefinitionVersionJpaEntity> findByProcessDefinitionIdAndVersionNumber(
      UUID processDefinitionId, int versionNumber);

  List<ProcessDefinitionVersionJpaEntity> findByProcessDefinitionIdOrderByVersionNumberDesc(
      UUID processDefinitionId);
}
