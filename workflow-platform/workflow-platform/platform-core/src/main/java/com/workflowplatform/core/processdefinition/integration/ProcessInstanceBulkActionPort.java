package com.workflowplatform.core.processdefinition.integration;

import java.util.UUID;

public interface ProcessInstanceBulkActionPort {

  UUID requestArchiveTermination(UUID processDefinitionId, String reason, UUID actorId);

  UUID requestSuspendRunningInstances(UUID processDefinitionId, String reason, UUID actorId);
}
