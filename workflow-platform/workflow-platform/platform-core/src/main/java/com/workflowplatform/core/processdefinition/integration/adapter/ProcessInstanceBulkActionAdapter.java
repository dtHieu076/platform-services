package com.workflowplatform.core.processdefinition.integration.adapter;

import com.workflowplatform.core.processdefinition.integration.ProcessInstanceBulkActionPort;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class ProcessInstanceBulkActionAdapter implements ProcessInstanceBulkActionPort {

  @Override
  public UUID requestArchiveTermination(UUID processDefinitionId, String reason, UUID actorId) {
    // Code cũ giữ nguyên — placeholder trả random UUID
    return UUID.randomUUID();
  }

  @Override
  public UUID requestSuspendRunningInstances(
      UUID processDefinitionId, String reason, UUID actorId) {
    // Code cũ giữ nguyên — placeholder trả random UUID
    return UUID.randomUUID();
  }
}
