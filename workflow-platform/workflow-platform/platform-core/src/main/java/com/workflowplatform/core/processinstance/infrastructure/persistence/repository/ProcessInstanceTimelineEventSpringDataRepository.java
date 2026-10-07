package com.workflowplatform.core.processinstance.infrastructure.persistence.repository;

import com.workflowplatform.core.processinstance.infrastructure.persistence.entity.ProcessInstanceTimelineEventJpaEntity;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface ProcessInstanceTimelineEventSpringDataRepository
    extends JpaRepository<ProcessInstanceTimelineEventJpaEntity, UUID>,
        JpaSpecificationExecutor<ProcessInstanceTimelineEventJpaEntity> {

  boolean existsByProcessInstanceIdAndZeebePosition(UUID processInstanceId, Long zeebePosition);
}
