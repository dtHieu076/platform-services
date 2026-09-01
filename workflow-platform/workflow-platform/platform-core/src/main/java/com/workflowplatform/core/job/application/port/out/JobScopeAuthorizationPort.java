package com.workflowplatform.core.job.application.port.out;

import java.util.Set;
import java.util.UUID;

public interface JobScopeAuthorizationPort {
    void requireReadableJobScope(boolean platformAdmin, Set<UUID> scopedTeamIds);
}
