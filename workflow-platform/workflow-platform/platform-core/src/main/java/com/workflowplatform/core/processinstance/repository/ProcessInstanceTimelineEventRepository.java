package com.workflowplatform.core.processinstance.repository;

import com.workflowplatform.core.processinstance.entity.ProcessInstanceTimelineEventEntity;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface ProcessInstanceTimelineEventRepository
    extends JpaRepository<ProcessInstanceTimelineEventEntity, UUID>,
        JpaSpecificationExecutor<ProcessInstanceTimelineEventEntity> {

  boolean existsByProcessInstanceIdAndZeebePosition(UUID processInstanceId, Long zeebePosition);

  List<ProcessInstanceTimelineEventEntity>
      findByProcessInstanceIdAndEventTypeInOrderByOccurredAtAsc(
          UUID processInstanceId, Collection<String> eventTypes);
}
