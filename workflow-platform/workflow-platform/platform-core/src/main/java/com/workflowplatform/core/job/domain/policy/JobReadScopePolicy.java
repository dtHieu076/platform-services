package com.workflowplatform.core.job.domain.policy;

import java.util.Set;
import java.util.UUID;

public final class JobReadScopePolicy {
    public void validateReadableScope(boolean platformAdmin, Set<UUID> scopedTeamIds) {
        if (platformAdmin) {
            return;
        }
        if (scopedTeamIds == null || scopedTeamIds.isEmpty()) {
            throw new IllegalStateException("JOB_READ_SCOPE_REQUIRED");
        }
    }
}
