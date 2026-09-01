package com.workflowplatform.core.usertask.application.port.out;

import com.workflowplatform.core.usertask.domain.model.UserTask;
import java.util.UUID;

public interface UserTaskAuditPort {
    void recordAssigned(UUID environmentId, UserTask before, UserTask after, String reason);
    void recordClaimed(UUID environmentId, UserTask before, UserTask after, String reason);
    void recordUnclaimed(UUID environmentId, UserTask before, UserTask after, String reason);
    void recordCompleted(UUID environmentId, UserTask before, UserTask after, String reason);
    void recordSynced(UUID environmentId, UserTask after);
}
