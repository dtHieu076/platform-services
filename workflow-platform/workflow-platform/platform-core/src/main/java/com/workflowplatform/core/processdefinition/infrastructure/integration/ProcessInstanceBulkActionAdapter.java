package com.workflowplatform.core.processdefinition.infrastructure.integration;

import com.workflowplatform.core.processdefinition.application.port.out.ProcessInstanceBulkActionPort;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public final class ProcessInstanceBulkActionAdapter implements ProcessInstanceBulkActionPort {

  @Override
  public UUID requestArchiveTermination(UUID processDefinitionId, String reason, UUID actorId) {
    return UUID.randomUUID();
  }

  @Override
  public UUID requestSuspendRunningInstances(
      UUID processDefinitionId, String reason, UUID actorId) {
    return UUID.randomUUID();
  }
}
