package com.workflowplatform.core.incident.integration;

import java.util.UUID;

public interface ProcessDefinitionLookupPort {
  String processName(UUID processDefinitionId);
}
