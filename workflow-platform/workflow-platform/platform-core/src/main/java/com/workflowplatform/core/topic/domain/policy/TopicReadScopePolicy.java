package com.workflowplatform.core.topic.domain.policy;

import java.util.Set;
import java.util.UUID;

public final class TopicReadScopePolicy {
    public void validateReadable(boolean platformAdmin, Set<UUID> scopedTeamIds) {
        if (platformAdmin) {
            return;
        }
        if (scopedTeamIds == null || scopedTeamIds.isEmpty()) {
            throw new IllegalStateException("TOPIC_READ_SCOPE_REQUIRED");
        }
    }

    public void validateWritable(boolean platformAdmin, Set<UUID> scopedTeamIds) {
        if (platformAdmin) {
            return;
        }
        if (scopedTeamIds == null || scopedTeamIds.isEmpty()) {
            throw new IllegalStateException("TOPIC_WRITE_SCOPE_REQUIRED");
        }
    }
}
