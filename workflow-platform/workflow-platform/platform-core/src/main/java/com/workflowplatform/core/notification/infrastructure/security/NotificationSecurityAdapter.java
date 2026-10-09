package com.workflowplatform.core.notification.infrastructure.security;

import com.workflowplatform.core.notification.application.port.out.NotificationSecurityPort;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public final class NotificationSecurityAdapter implements NotificationSecurityPort {
  @Override
  public UUID currentActorId() {
    return new UUID(0L, 0L);
  }

  @Override
  public void assertTeamScope(UUID ownerTeamId) {
    // Boundary adapter. Wire to ScopeGuard/AuthContextService when stable contract is verified.
  }
}
