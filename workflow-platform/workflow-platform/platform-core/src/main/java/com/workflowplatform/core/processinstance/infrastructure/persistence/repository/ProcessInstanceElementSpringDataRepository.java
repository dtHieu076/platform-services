package com.workflowplatform.core.processinstance.infrastructure.persistence.repository;

import com.workflowplatform.core.processinstance.infrastructure.persistence.entity.ProcessInstanceElementJpaEntity;
import java.util.*;
import org.springframework.data.jpa.repository.*;

public interface ProcessInstanceElementSpringDataRepository
    extends JpaRepository<ProcessInstanceElementJpaEntity, UUID> {

  List<ProcessInstanceElementJpaEntity> findByProcessInstanceIdOrderByActivatedAtAsc(
      UUID processInstanceId);

  List<ProcessInstanceElementJpaEntity> findByProcessInstanceIdAndState(
      UUID processInstanceId, String state);

  Optional<ProcessInstanceElementJpaEntity> findByElementInstanceKey(Long elementInstanceKey);
}
