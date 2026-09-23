package com.workflowplatform.core.incident.infrastructure.persistence.repository;

import com.workflowplatform.core.incident.infrastructure.persistence.entity.IncidentJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import java.util.*;

public interface IncidentSpringDataRepository extends JpaRepository<IncidentJpaEntity, UUID>, JpaSpecificationExecutor<IncidentJpaEntity> {

    List<IncidentJpaEntity> findByProcessInstanceIdAndStatus(UUID processInstanceId, String status);

    List<IncidentJpaEntity> findByProcessInstanceIdOrderByCreatedAtAsc(UUID processInstanceId);

    long countByProcessInstanceIdAndStatus(UUID processInstanceId, String status);

    long countByProcessDefinitionIdAndStatus(
            UUID processDefinitionId,
            String status
    );
}
