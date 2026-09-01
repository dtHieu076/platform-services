package com.workflowplatform.core.topic.application.port.out;

import java.util.Set;
import java.util.UUID;

public interface TopicScopeAuthorizationPort {
    void requireReadableTopicScope(boolean platformAdmin, Set<UUID> scopedTeamIds);
    void requireWritableTopicScope(boolean platformAdmin, Set<UUID> scopedTeamIds);
}
