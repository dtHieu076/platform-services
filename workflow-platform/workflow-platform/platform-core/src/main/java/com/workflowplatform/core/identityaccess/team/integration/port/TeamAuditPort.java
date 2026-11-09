package com.workflowplatform.core.identityaccess.team.integration.port;

import java.util.Map;
import java.util.UUID;

public interface TeamAuditPort {

  void teamCreated(
      UUID actorId, UUID teamId, String name, String displayName, Map<String, Object> details);

  void teamUpdated(
      UUID actorId,
      UUID teamId,
      String displayName,
      Map<String, Object> beforeState,
      Map<String, Object> afterState);

  void teamDeleted(UUID actorId, UUID teamId, String name, String reason);
}
