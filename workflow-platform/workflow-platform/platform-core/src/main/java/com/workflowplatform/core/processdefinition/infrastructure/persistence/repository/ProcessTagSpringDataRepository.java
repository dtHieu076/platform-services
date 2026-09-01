package com.workflowplatform.core.processdefinition.infrastructure.persistence.repository;

import com.workflowplatform.core.processdefinition.infrastructure.persistence.entity.ProcessTagJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface ProcessTagSpringDataRepository extends JpaRepository<ProcessTagJpaEntity, UUID> {
    List<ProcessTagJpaEntity> findByProcessDefinitionId(UUID processDefinitionId);
    void deleteByProcessDefinitionId(UUID processDefinitionId);
}
