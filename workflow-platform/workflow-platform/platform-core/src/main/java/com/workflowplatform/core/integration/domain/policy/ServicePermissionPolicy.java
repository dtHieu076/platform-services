package com.workflowplatform.core.integration.domain.policy;

import java.util.Set;
import java.util.UUID;

public final class ServicePermissionPolicy {
    public void validateProcessPermissions(Set<UUID> processDefinitionIds) {
        if (processDefinitionIds == null) {
            throw new IllegalArgumentException("processDefinitionIds required");
        }
    }

    public void validateTopicPermissions(Set<String> topicNames) {
        if (topicNames == null) {
            throw new IllegalArgumentException("topicNames required");
        }
    }
}
