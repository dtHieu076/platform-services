package com.workflowplatform.core.usertask.domain.policy;

import java.util.Set;
import java.util.UUID;

public final class UserTaskReadScopePolicy {
    public void validateReadable(boolean platformAdmin, Set<UUID> scopedTeamIds) {
        if (platformAdmin) {
            return;
        }
        if (scopedTeamIds == null || scopedTeamIds.isEmpty()) {
            throw new IllegalStateException("USER_TASK_READ_SCOPE_REQUIRED");
        }
    }

    public void validateWritable(boolean platformAdmin, Set<UUID> scopedTeamIds) {
        if (platformAdmin) {
            return;
        }
        if (scopedTeamIds == null || scopedTeamIds.isEmpty()) {
            throw new IllegalStateException("USER_TASK_WRITE_SCOPE_REQUIRED");
        }
    }
}
