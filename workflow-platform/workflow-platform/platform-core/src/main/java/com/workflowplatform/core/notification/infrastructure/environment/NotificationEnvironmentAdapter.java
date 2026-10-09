package com.workflowplatform.core.notification.infrastructure.environment;

import com.workflowplatform.core.notification.application.port.out.NotificationEnvironmentPort;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public final class NotificationEnvironmentAdapter implements NotificationEnvironmentPort {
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
