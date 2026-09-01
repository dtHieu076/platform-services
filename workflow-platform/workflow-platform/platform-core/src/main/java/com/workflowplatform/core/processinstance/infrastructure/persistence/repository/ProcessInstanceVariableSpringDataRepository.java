package com.workflowplatform.core.processinstance.infrastructure.persistence.repository;

import com.workflowplatform.core.processinstance.infrastructure.persistence.entity.ProcessInstanceVariableJpaEntity;
import org.springframework.data.jpa.repository.*;
import java.util.*;

public interface ProcessInstanceVariableSpringDataRepository extends JpaRepository<ProcessInstanceVariableJpaEntity, UUID> {
  List<ProcessInstanceVariableJpaEntity> findByProcessInstanceId(UUID processInstanceId);
}
