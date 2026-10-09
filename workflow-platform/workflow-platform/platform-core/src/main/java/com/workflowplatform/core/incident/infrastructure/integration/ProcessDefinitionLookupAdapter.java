package com.workflowplatform.core.incident.infrastructure.integration;

import com.workflowplatform.core.incident.application.port.out.ProcessDefinitionLookupPort;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public final class ProcessDefinitionLookupAdapter implements ProcessDefinitionLookupPort {
  public String processName(UUID processDefinitionId) {
    return processDefinitionId == null ? null : processDefinitionId.toString();
  }
}
