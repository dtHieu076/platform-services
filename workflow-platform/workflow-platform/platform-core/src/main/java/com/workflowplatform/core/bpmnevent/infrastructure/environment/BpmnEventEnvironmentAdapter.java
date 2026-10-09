package com.workflowplatform.core.bpmnevent.infrastructure.environment;

import com.workflowplatform.core.bpmnevent.application.port.out.BpmnEventEnvironmentPort;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public final class BpmnEventEnvironmentAdapter implements BpmnEventEnvironmentPort {
  @Override
  public UUID resolve(String environment) {
    if (environment == null || environment.isBlank()) {
      throw new IllegalArgumentException("environment is required");
    }
    try {
      return UUID.fromString(environment);
    } catch (IllegalArgumentException ignored) {
      return UUID.nameUUIDFromBytes(environment.trim().getBytes(StandardCharsets.UTF_8));
    }
  }
}
