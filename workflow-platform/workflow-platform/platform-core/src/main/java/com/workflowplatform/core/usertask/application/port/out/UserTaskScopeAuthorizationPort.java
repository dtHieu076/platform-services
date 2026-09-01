package com.workflowplatform.core.usertask.application.port.out;

import java.util.Set;
import java.util.UUID;

public interface UserTaskScopeAuthorizationPort {
    void requireReadableUserTaskScope(boolean platformAdmin, Set<UUID> scopedTeamIds);
    void requireWritableUserTaskScope(boolean platformAdmin, Set<UUID> scopedTeamIds);
}
