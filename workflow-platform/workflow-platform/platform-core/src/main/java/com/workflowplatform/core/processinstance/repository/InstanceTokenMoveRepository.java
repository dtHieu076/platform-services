package com.workflowplatform.core.processinstance.repository;

import com.workflowplatform.core.processinstance.entity.InstanceTokenMoveEntity;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InstanceTokenMoveRepository extends JpaRepository<InstanceTokenMoveEntity, UUID> {

  List<InstanceTokenMoveEntity> findByProcessInstanceIdOrderByMovedAtAsc(UUID processInstanceId);
}
