package com.workflowplatform.core.incident.integration;

import java.util.UUID;

public interface ProcessInstanceLookupPort {
  boolean belongsToEnvironment(UUID processInstanceId, UUID environmentId);
}
