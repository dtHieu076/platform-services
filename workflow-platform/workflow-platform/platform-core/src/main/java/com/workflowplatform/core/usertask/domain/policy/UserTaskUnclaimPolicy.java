package com.workflowplatform.core.usertask.domain.policy;

import com.workflowplatform.core.usertask.domain.model.UserTask;
import java.util.Objects;
import org.springframework.stereotype.Component;

@Component
public final class UserTaskUnclaimPolicy {
  public void validate(UserTask task) {
    Objects.requireNonNull(task, "task");
    if (task.state().completed()) {
      throw new IllegalStateException("USER_TASK_ALREADY_COMPLETED");
    }
    if (task.assignee() == null
        || task.assignee().value() == null
        || task.assignee().value().isBlank()) {
      throw new IllegalStateException("USER_TASK_NOT_CLAIMED");
    }
  }
}
