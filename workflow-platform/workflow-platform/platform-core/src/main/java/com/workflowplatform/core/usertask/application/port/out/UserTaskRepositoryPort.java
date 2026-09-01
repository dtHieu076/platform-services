package com.workflowplatform.core.usertask.application.port.out;

import com.workflowplatform.core.usertask.domain.model.UserTask;
import java.util.Optional;
import java.util.UUID;

public interface UserTaskRepositoryPort {
    Optional<UserTask> findById(UUID environmentId, UUID userTaskId);
    Optional<UserTask> findByZeebeUserTaskKey(UUID environmentId, Long zeebeUserTaskKey);
    UserTask save(UserTask userTask);
}
