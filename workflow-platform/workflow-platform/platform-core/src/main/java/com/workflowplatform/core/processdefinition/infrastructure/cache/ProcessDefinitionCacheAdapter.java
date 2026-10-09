package com.workflowplatform.core.processdefinition.infrastructure.cache;

import com.workflowplatform.core.processdefinition.application.port.out.ProcessDefinitionCachePort;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public final class ProcessDefinitionCacheAdapter implements ProcessDefinitionCachePort {
  public void evictDefinition(UUID processDefinitionId) {}

  public void evictList(UUID environmentId) {}
}
