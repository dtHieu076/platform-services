package com.workflowplatform.core.usertask.domain.policy;

import com.workflowplatform.core.usertask.domain.model.UserTask;
import com.workflowplatform.core.usertask.domain.valueobject.Assignee;
import java.util.Objects;
import org.springframework.stereotype.Component;

@Component
public final class UserTaskClaimPolicy {
  public void validate(UserTask task, Assignee assignee) {
    Objects.requireNonNull(task, "task");
    if (task.state().completed()) {
      throw new IllegalStateException("USER_TASK_ALREADY_COMPLETED");
    }
    if (task.assignee() != null
        && task.assignee().value() != null
        && !task.assignee().value().isBlank()) {
      throw new IllegalStateException("USER_TASK_ALREADY_CLAIMED");
    }
    if (assignee == null || assignee.value() == null || assignee.value().isBlank()) {
      throw new IllegalArgumentException("USER_TASK_CLAIMER_REQUIRED");
    }
  }
}
