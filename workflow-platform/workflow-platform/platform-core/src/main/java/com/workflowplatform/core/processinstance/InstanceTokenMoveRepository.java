package com.workflowplatform.core.processinstance;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

/** Repository for instance_token_moves (UC-22 audit trail). */
public interface InstanceTokenMoveRepository extends JpaRepository<InstanceTokenMoveEntity, UUID> {

    List<InstanceTokenMoveEntity> findByProcessInstanceIdOrderByMovedAtDesc(UUID processInstanceId);
}
