package com.workflow_platform.core.processinstance;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.UUID;

@Repository
public interface InstanceVariableHistoryRepository extends JpaRepository<InstanceVariableHistoryEntity, UUID> {
    List<InstanceVariableHistoryEntity> findByProcessInstanceId(UUID processInstanceId);
}
