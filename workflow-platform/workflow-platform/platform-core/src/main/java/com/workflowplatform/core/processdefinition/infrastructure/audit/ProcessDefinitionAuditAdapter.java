package com.workflowplatform.core.processdefinition.infrastructure.audit;

import com.workflowplatform.core.processdefinition.application.port.out.ProcessDefinitionAuditPort;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public final class ProcessDefinitionAuditAdapter implements ProcessDefinitionAuditPort {
  public void deployed(UUID actorId, UUID processDefinitionId, int versionNumber) {}

  public void suspended(UUID actorId, UUID processDefinitionId, String reason) {}

  public void activated(UUID actorId, UUID processDefinitionId, String reason) {}

  public void archived(UUID actorId, UUID processDefinitionId, String reason) {}

  public void unarchived(UUID actorId, UUID processDefinitionId, String reason) {}

  public void ownerChanged(UUID actorId, UUID processDefinitionId, UUID ownerTeamId) {}

  public void metadataUpdated(UUID actorId, UUID processDefinitionId) {}

  public void migrationRequested(UUID actorId, UUID processDefinitionId, int targetVersion) {}

  public void validated(UUID actorId, String bpmnProcessId, boolean valid) {}
}
