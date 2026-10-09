package com.workflowplatform.core.usertask.infrastructure.persistence.repository;

import com.workflowplatform.core.usertask.infrastructure.persistence.entity.UserTaskJpaEntity;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface UserTaskSpringDataRepository
    extends JpaRepository<UserTaskJpaEntity, UUID>, JpaSpecificationExecutor<UserTaskJpaEntity> {
  Optional<UserTaskJpaEntity> findByIdAndEnvironmentId(UUID id, UUID environmentId);

  Optional<UserTaskJpaEntity> findByEnvironmentIdAndZeebeUserTaskKey(
      UUID environmentId, Long zeebeUserTaskKey);
}
