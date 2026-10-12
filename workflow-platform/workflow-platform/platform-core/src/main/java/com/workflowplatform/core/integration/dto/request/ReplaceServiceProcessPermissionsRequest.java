package com.workflowplatform.core.integration.dto.request;

import java.util.Set;
import java.util.UUID;

public record ReplaceServiceProcessPermissionsRequest(
    Set<UUID> processDefinitionIds, String reason) {

  public ReplaceServiceProcessPermissionsRequest {
    processDefinitionIds =
        processDefinitionIds == null ? Set.of() : Set.copyOf(processDefinitionIds);
  }
}
