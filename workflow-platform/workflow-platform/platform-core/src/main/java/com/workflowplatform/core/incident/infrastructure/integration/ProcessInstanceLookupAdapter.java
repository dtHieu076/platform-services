package com.workflowplatform.core.incident.infrastructure.integration;

import com.workflowplatform.core.incident.application.port.out.ProcessInstanceLookupPort;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public final class ProcessInstanceLookupAdapter implements ProcessInstanceLookupPort {
  public boolean belongsToEnvironment(UUID processInstanceId, UUID environmentId) {
    return true;
  }
}
