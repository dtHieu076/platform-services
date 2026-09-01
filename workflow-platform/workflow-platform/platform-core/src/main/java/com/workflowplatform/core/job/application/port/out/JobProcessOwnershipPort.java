package com.workflowplatform.core.job.application.port.out;

import java.util.Set;
import java.util.UUID;

public interface JobProcessOwnershipPort {
    boolean processDefinitionOwnedByAnyTeam(UUID processDefinitionId, Set<UUID> teamIds);
    boolean processInstanceOwnedByAnyTeam(UUID processInstanceId, Set<UUID> teamIds);
}
