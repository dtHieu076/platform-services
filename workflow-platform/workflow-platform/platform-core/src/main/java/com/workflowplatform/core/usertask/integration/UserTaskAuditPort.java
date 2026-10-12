package com.workflowplatform.core.usertask.integration;

import com.workflowplatform.core.usertask.entity.UserTaskEntity;
import java.util.UUID;

public interface UserTaskAuditPort {

  void recordAssigned(UUID environmentId, UserTaskEntity task, String reason);

  void recordClaimed(UUID environmentId, UserTaskEntity task, String reason);

  void recordUnclaimed(UUID environmentId, UserTaskEntity task, String reason);

  void recordCompleted(UUID environmentId, UserTaskEntity task, String reason);

  void recordSynced(UUID environmentId, UserTaskEntity task);
}
