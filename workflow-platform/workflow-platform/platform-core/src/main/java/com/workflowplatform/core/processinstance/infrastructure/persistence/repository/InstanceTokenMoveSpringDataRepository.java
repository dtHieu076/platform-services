package com.workflowplatform.core.processinstance.infrastructure.persistence.repository;

import com.workflowplatform.core.processinstance.infrastructure.persistence.entity.InstanceTokenMoveJpaEntity;
import org.springframework.data.jpa.repository.*;
import java.util.*;

public interface InstanceTokenMoveSpringDataRepository extends JpaRepository<InstanceTokenMoveJpaEntity, UUID> {
  List<InstanceTokenMoveJpaEntity> findByProcessInstanceIdOrderByMovedAtAsc(UUID processInstanceId);
}
