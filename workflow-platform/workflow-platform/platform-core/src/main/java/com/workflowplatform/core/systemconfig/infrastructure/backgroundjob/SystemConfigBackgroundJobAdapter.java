package com.workflowplatform.core.systemconfig.infrastructure.backgroundjob;

import com.workflowplatform.core.systemconfig.application.port.out.SystemConfigBackgroundJobPort;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public final class SystemConfigBackgroundJobAdapter implements SystemConfigBackgroundJobPort {
  @Override
  public UUID enqueueRestore(
      UUID environmentId, Map<String, Object> config, String reason, UUID actorId) {
    return UUID.randomUUID();
  }
}
