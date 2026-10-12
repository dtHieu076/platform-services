package com.workflowplatform.core.processinstance.repository;

import com.workflowplatform.core.processinstance.entity.ProcessInstanceTimelineEventEntity;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface ProcessInstanceTimelineEventRepository
    extends JpaRepository<ProcessInstanceTimelineEventEntity, UUID>,
        JpaSpecificationExecutor<ProcessInstanceTimelineEventEntity> {

  boolean existsByProcessInstanceIdAndZeebePosition(UUID processInstanceId, Long zeebePosition);
}
