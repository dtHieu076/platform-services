package com.workflowplatform.core.processdefinition.infrastructure.persistence.repository;

import com.workflowplatform.core.processdefinition.infrastructure.persistence.entity.ProcessTagJpaEntity;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProcessTagSpringDataRepository extends JpaRepository<ProcessTagJpaEntity, UUID> {
  List<ProcessTagJpaEntity> findByProcessDefinitionId(UUID processDefinitionId);

  void deleteByProcessDefinitionId(UUID processDefinitionId);
}
