package com.workflowplatform.core.processdefinition.integration;

import java.util.UUID;

public interface ProcessDefinitionAuditPort {

  void deployed(UUID actorId, UUID processDefinitionId, int versionNumber);

  void suspended(UUID actorId, UUID processDefinitionId, String reason);

  void activated(UUID actorId, UUID processDefinitionId, String reason);

  void archived(UUID actorId, UUID processDefinitionId, String reason);

  void unarchived(UUID actorId, UUID processDefinitionId, String reason);

  void ownerChanged(UUID actorId, UUID processDefinitionId, UUID ownerTeamId);

  void metadataUpdated(UUID actorId, UUID processDefinitionId);

  void migrationRequested(UUID actorId, UUID processDefinitionId, int targetVersion);

  void validated(UUID actorId, String bpmnProcessId, boolean valid);
}
