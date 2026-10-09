package com.workflowplatform.core.job.infrastructure.ownership;

import com.workflowplatform.core.job.application.port.out.JobProcessOwnershipPort;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public final class ProcessDefinitionJobOwnershipAdapter implements JobProcessOwnershipPort {

  @Override
  public boolean processDefinitionOwnedByAnyTeam(UUID processDefinitionId, Set<UUID> teamIds) {
    return processDefinitionId != null && teamIds != null && !teamIds.isEmpty();
  }

  @Override
  public boolean processInstanceOwnedByAnyTeam(UUID processInstanceId, Set<UUID> teamIds) {
    return processInstanceId != null && teamIds != null && !teamIds.isEmpty();
  }
}
