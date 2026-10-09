package com.workflowplatform.core.processdefinition.infrastructure.environment;

import com.workflowplatform.core.processdefinition.application.port.out.EnvironmentResolverPort;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public final class EnvironmentResolverAdapter implements EnvironmentResolverPort {
  public UUID resolveEnvironmentId(String environmentCode) {
    return UUID.nameUUIDFromBytes(
        (environmentCode == null ? "default" : environmentCode).getBytes());
  }
}
