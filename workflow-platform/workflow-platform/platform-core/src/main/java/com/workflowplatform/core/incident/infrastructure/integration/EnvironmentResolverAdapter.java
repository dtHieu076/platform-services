package com.workflowplatform.core.incident.infrastructure.integration;

import com.workflowplatform.core.incident.application.port.out.EnvironmentResolverPort;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public final class EnvironmentResolverAdapter implements EnvironmentResolverPort {
  public UUID resolve(String environment) {
    return UUID.nameUUIDFromBytes((environment == null ? "default" : environment).getBytes());
  }
}
