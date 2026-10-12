package com.workflowplatform.core.processdefinition.repository;

import com.workflowplatform.core.processdefinition.entity.ProcessTagEntity;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProcessTagRepository extends JpaRepository<ProcessTagEntity, UUID> {

  List<ProcessTagEntity> findByProcessDefinitionId(UUID processDefinitionId);

  void deleteByProcessDefinitionId(UUID processDefinitionId);
}
