package com.workflowplatform.core.processdefinition.repository;

import com.workflowplatform.core.processdefinition.entity.ProcessDefinitionVersionEntity;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProcessDefinitionVersionRepository
    extends JpaRepository<ProcessDefinitionVersionEntity, UUID> {

  Optional<ProcessDefinitionVersionEntity> findByProcessDefinitionIdAndVersionNumber(
      UUID processDefinitionId, int versionNumber);

  List<ProcessDefinitionVersionEntity> findByProcessDefinitionIdOrderByVersionNumberDesc(
      UUID processDefinitionId);

  default Optional<ProcessDefinitionVersionEntity> findByDefinitionIdAndVersion(
      UUID processDefinitionId, int versionNumber) {
    return findByProcessDefinitionIdAndVersionNumber(processDefinitionId, versionNumber);
  }
}
