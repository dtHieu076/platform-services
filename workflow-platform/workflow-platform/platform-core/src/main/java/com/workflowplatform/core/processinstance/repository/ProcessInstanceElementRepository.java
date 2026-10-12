package com.workflowplatform.core.processinstance.repository;

import com.workflowplatform.core.processinstance.entity.ProcessInstanceElementEntity;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProcessInstanceElementRepository
    extends JpaRepository<ProcessInstanceElementEntity, UUID> {

  List<ProcessInstanceElementEntity> findByProcessInstanceIdOrderByActivatedAtAsc(
      UUID processInstanceId);

  List<ProcessInstanceElementEntity> findByProcessInstanceIdAndState(
      UUID processInstanceId, String state);

  default List<ProcessInstanceElementEntity> findActiveByProcessInstanceId(UUID processInstanceId) {
    return findByProcessInstanceIdAndState(
        processInstanceId, ProcessInstanceElementEntity.STATE_ACTIVE);
  }

  Optional<ProcessInstanceElementEntity> findByElementInstanceKey(Long elementInstanceKey);
}
