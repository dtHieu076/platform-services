package com.workflowplatform.core.usertask.repository;

import com.workflowplatform.core.usertask.entity.UserTaskEntity;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface UserTaskRepository
    extends JpaRepository<UserTaskEntity, UUID>, JpaSpecificationExecutor<UserTaskEntity> {

  Optional<UserTaskEntity> findByIdAndEnvironmentId(UUID id, UUID environmentId);

  Optional<UserTaskEntity> findByEnvironmentIdAndZeebeUserTaskKey(
      UUID environmentId, Long zeebeUserTaskKey);
}
