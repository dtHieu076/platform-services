package com.workflowplatform.core.usertask;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface UserTaskRepository extends JpaRepository<UserTaskEntity, UUID>,
        JpaSpecificationExecutor<UserTaskEntity>, UserTaskRepositoryCustom {

    Optional<UserTaskEntity> findByZeebeUserTaskKey(long zeebeUserTaskKey);

    Optional<UserTaskEntity> findByIdAndEnvironmentId(UUID id, UUID environmentId);
}